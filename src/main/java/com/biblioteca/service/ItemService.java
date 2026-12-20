package com.biblioteca.service;

import com.biblioteca.dto.ImportBookRequest;
import com.biblioteca.dto.ItemRequest;
import com.biblioteca.dto.ItemResponse;
import com.biblioteca.dto.PageResponse;
import com.biblioteca.dto.TopItemResponse;
import com.biblioteca.entity.Author;
import com.biblioteca.entity.Book;
import com.biblioteca.entity.Category;
import com.biblioteca.entity.Dvd;
import com.biblioteca.entity.Item;
import com.biblioteca.entity.ItemType;
import com.biblioteca.entity.Magazine;
import com.biblioteca.exception.BadRequestException;
import com.biblioteca.exception.ConflictException;
import com.biblioteca.exception.NotFoundException;
import com.biblioteca.repository.AuthorRepository;
import com.biblioteca.repository.BookRepository;
import com.biblioteca.repository.CategoryRepository;
import com.biblioteca.repository.ItemRepository;
import com.biblioteca.repository.LoanRepository;
import com.biblioteca.repository.ReviewRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Service
@Transactional
public class ItemService {

    private final ItemRepository itemRepository;
    private final BookRepository bookRepository;
    private final CategoryRepository categoryRepository;
    private final AuthorRepository authorRepository;
    private final ReviewRepository reviewRepository;
    private final LoanRepository loanRepository;
    private final OpenLibraryService openLibraryService;
    private final CloudinaryService cloudinaryService;

    public ItemService(ItemRepository itemRepository, BookRepository bookRepository,
                       CategoryRepository categoryRepository, AuthorRepository authorRepository,
                       ReviewRepository reviewRepository, LoanRepository loanRepository,
                       OpenLibraryService openLibraryService, CloudinaryService cloudinaryService) {
        this.itemRepository = itemRepository;
        this.bookRepository = bookRepository;
        this.categoryRepository = categoryRepository;
        this.authorRepository = authorRepository;
        this.reviewRepository = reviewRepository;
        this.loanRepository = loanRepository;
        this.openLibraryService = openLibraryService;
        this.cloudinaryService = cloudinaryService;
    }

    // ---------------------------------------------------------------- lettura

    @Transactional(readOnly = true)
    public PageResponse<ItemResponse> search(String title, ItemType type, Long categoryId, Boolean onlyAvailable,
                                             String author, String sortBy, String direction, int page, int size) {
        // Campi su cui e' permesso ordinare (cosi' nessuno puo' passare nomi di campo strani)
        if (!sortBy.equals("title") && !sortBy.equals("publishYear")
                && !sortBy.equals("availableCopies") && !sortBy.equals("createdAt")) {
            throw new BadRequestException("sortBy must be one of: title, publishYear, availableCopies, createdAt");
        }
        Sort sort = direction.equalsIgnoreCase("desc") ? Sort.by(sortBy).descending() : Sort.by(sortBy).ascending();

        String titleFilter = (title == null) ? "" : title.trim();
        String authorFilter = (author == null) ? "" : author.trim();
        String typeFilter = (type == null) ? "" : type.name();
        long categoryFilter = (categoryId == null) ? 0 : categoryId;
        boolean availableFilter = (onlyAvailable != null && onlyAvailable);

        Page<Item> result = itemRepository.search(titleFilter, typeFilter, categoryFilter, availableFilter,
                authorFilter, PageRequest.of(page, size, sort));

        List<ItemResponse> content = new ArrayList<>();
        for (Item item : result.getContent()) {
            content.add(toResponse(item));
        }
        return PageResponse.of(content, result);
    }

    @Transactional(readOnly = true)
    public ItemResponse getById(Long id) {
        return toResponse(findItem(id));
    }

    @Transactional(readOnly = true)
    public List<TopItemResponse> topBorrowed(int limit) {
        return loanRepository.findTopBorrowed(PageRequest.of(0, limit));
    }

    // ---------------------------------------------------------------- scrittura

    public ItemResponse create(ItemRequest request) {
        Item item;
        if (request.type() == ItemType.BOOK) {
            if (request.isbn() == null) {
                throw new BadRequestException("ISBN is required for a BOOK");
            }
            if (bookRepository.existsByIsbn(request.isbn())) {
                throw new ConflictException("A book with this ISBN already exists");
            }
            item = new Book();
        } else if (request.type() == ItemType.MAGAZINE) {
            if (request.issueNumber() == null) {
                throw new BadRequestException("issueNumber is required for a MAGAZINE");
            }
            item = new Magazine();
        } else {
            if (request.durationMinutes() == null) {
                throw new BadRequestException("durationMinutes is required for a DVD");
            }
            item = new Dvd();
        }

        item.setCreatedAt(LocalDateTime.now());
        item.setTotalCopies(request.totalCopies());
        item.setAvailableCopies(request.totalCopies());
        fillFields(item, request);
        return toResponse(itemRepository.save(item));
    }

    public ItemResponse update(Long id, ItemRequest request) {
        Item item = findItem(id);

        // il tipo non si puo' cambiare dopo la creazione
        if (!typeOf(item).equals(request.type().name())) {
            throw new BadRequestException("The type of an item cannot be changed");
        }
        if (item instanceof Book && request.isbn() != null) {
            Book book = (Book) item;
            boolean changed = !request.isbn().equals(book.getIsbn());
            if (changed && bookRepository.existsByIsbn(request.isbn())) {
                throw new ConflictException("A book with this ISBN already exists");
            }
        }

        // se cambiano le copie totali, aggiorniamo anche quelle disponibili
        int borrowed = item.getTotalCopies() - item.getAvailableCopies();
        if (request.totalCopies() < borrowed) {
            throw new BadRequestException("totalCopies cannot be lower than the copies currently on loan (" + borrowed + ")");
        }
        item.setTotalCopies(request.totalCopies());
        item.setAvailableCopies(request.totalCopies() - borrowed);

        fillFields(item, request);
        return toResponse(itemRepository.save(item));
    }

    public void delete(Long id) {
        Item item = findItem(id);
        itemRepository.delete(item); // se ci sono prestiti collegati il database rifiuta -> 409
        itemRepository.flush();
    }

    // Carica la copertina su Cloudinary
    public ItemResponse updateCover(Long id, MultipartFile file) {
        Item item = findItem(id);
        item.setCoverUrl(cloudinaryService.uploadImage(file, "biblioteca/covers"));
        return toResponse(itemRepository.save(item));
    }

    // Crea un libro leggendo i dati da Open Library tramite ISBN (API di terze parti)
    public ItemResponse importBook(ImportBookRequest request) {
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new ConflictException("A book with this ISBN already exists");
        }

        OpenLibraryService.BookInfo info = openLibraryService.fetchByIsbn(request.isbn());
        if (info.title.isBlank()) {
            throw new BadRequestException("Open Library returned a book without title");
        }

        // categoria: quella scelta dal bibliotecario, altrimenti quella suggerita da Open Library
        Category category;
        if (request.categoryId() != null) {
            category = findCategory(request.categoryId());
        } else {
            String name = (info.subject == null || info.subject.isBlank()) ? "General" : info.subject;
            category = categoryRepository.findByNameIgnoreCase(name).orElse(null);
            if (category == null) {
                category = new Category();
                category.setName(name);
                category = categoryRepository.save(category);
            }
        }

        Book book = new Book();
        book.setTitle(info.title);
        book.setIsbn(request.isbn());
        book.setPages(info.pages);
        book.setPublisher(info.publisher);
        book.setPublishYear(info.publishYear);
        book.setCoverUrl(info.coverUrl);
        book.setCategory(category);
        book.setAuthors(findOrCreateAuthors(info.authors));
        book.setTotalCopies(request.totalCopies());
        book.setAvailableCopies(request.totalCopies());
        book.setCreatedAt(LocalDateTime.now());
        return toResponse(itemRepository.save(book));
    }

    // ---------------------------------------------------------------- funzioni di supporto

    private Item findItem(Long id) {
        return itemRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Item " + id + " not found"));
    }

    private Category findCategory(Long id) {
        return categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category " + id + " not found"));
    }

    private String typeOf(Item item) {
        if (item instanceof Book) {
            return "BOOK";
        }
        if (item instanceof Magazine) {
            return "MAGAZINE";
        }
        return "DVD";
    }

    // Per ogni nome di autore: se esiste lo usa, altrimenti lo crea
    private List<Author> findOrCreateAuthors(List<String> names) {
        List<Author> authors = new ArrayList<>();
        if (names == null) {
            return authors;
        }
        for (String rawName : names) {
            String name = rawName.trim();
            if (name.isEmpty()) {
                continue;
            }
            Author author = authorRepository.findByNameIgnoreCase(name).orElse(null);
            if (author == null) {
                author = new Author();
                author.setName(name);
                author = authorRepository.save(author);
            }
            boolean alreadyAdded = false;
            for (Author a : authors) {
                if (a.getId().equals(author.getId())) {
                    alreadyAdded = true;
                }
            }
            if (!alreadyAdded) {
                authors.add(author);
            }
        }
        return authors;
    }

    // Copia i campi della richiesta nell'oggetto (usata sia da create che da update)
    private void fillFields(Item item, ItemRequest r) {
        item.setTitle(r.title().trim());
        item.setDescription(r.description());
        item.setPublishYear(r.publishYear());
        item.setCategory(findCategory(r.categoryId()));
        item.setAuthors(findOrCreateAuthors(r.authors()));

        if (item instanceof Book) {
            Book book = (Book) item;
            book.setIsbn(r.isbn());
            book.setPages(r.pages());
            book.setPublisher(r.publisher());
        } else if (item instanceof Magazine) {
            Magazine magazine = (Magazine) item;
            magazine.setIssueNumber(r.issueNumber());
            magazine.setIssn(r.issn());
        } else if (item instanceof Dvd) {
            Dvd dvd = (Dvd) item;
            dvd.setDurationMinutes(r.durationMinutes());
            dvd.setDirector(r.director());
        }
    }

    // Entity -> DTO (va chiamato dentro una transazione perche' legge category e authors)
    public ItemResponse toResponse(Item item) {
        List<String> authorNames = new ArrayList<>();
        for (Author a : item.getAuthors()) {
            authorNames.add(a.getName());
        }

        String type = typeOf(item);
        String isbn = null;
        Integer pages = null;
        String publisher = null;
        Integer issueNumber = null;
        String issn = null;
        Integer duration = null;
        String director = null;

        if (item instanceof Book) {
            Book b = (Book) item;
            isbn = b.getIsbn();
            pages = b.getPages();
            publisher = b.getPublisher();
        } else if (item instanceof Magazine) {
            Magazine m = (Magazine) item;
            issueNumber = m.getIssueNumber();
            issn = m.getIssn();
        } else if (item instanceof Dvd) {
            Dvd d = (Dvd) item;
            duration = d.getDurationMinutes();
            director = d.getDirector();
        }

        Double avg = reviewRepository.findAverageRating(item.getId());
        if (avg != null) {
            avg = Math.round(avg * 10.0) / 10.0; // una cifra decimale
        }

        Category category = item.getCategory();
        return new ItemResponse(item.getId(), type, item.getTitle(), item.getDescription(), item.getCoverUrl(),
                item.getPublishYear(), item.getTotalCopies(), item.getAvailableCopies(),
                category == null ? null : category.getId(), category == null ? null : category.getName(),
                authorNames, avg, isbn, pages, publisher, issueNumber, issn, duration, director);
    }
}
