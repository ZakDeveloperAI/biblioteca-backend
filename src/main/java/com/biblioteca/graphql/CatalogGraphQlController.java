package com.biblioteca.graphql;

import com.biblioteca.dto.ItemResponse;
import com.biblioteca.dto.TopItemResponse;
import com.biblioteca.entity.ItemType;
import com.biblioteca.service.ItemService;
import org.springframework.graphql.data.method.annotation.Argument;
import org.springframework.graphql.data.method.annotation.QueryMapping;
import org.springframework.stereotype.Controller;

import java.util.List;

// Estensione GraphQL: stesse informazioni del catalogo REST, ma il client sceglie i campi che vuole
@Controller
public class CatalogGraphQlController {

    private final ItemService itemService;

    public CatalogGraphQlController(ItemService itemService) {
        this.itemService = itemService;
    }

    @QueryMapping
    public List<ItemResponse> items(@Argument String title, @Argument String type, @Argument Boolean onlyAvailable,
                                    @Argument Integer page, @Argument Integer size) {
        ItemType itemType = null;
        if (type != null && !type.isBlank()) {
            itemType = ItemType.valueOf(type.toUpperCase());
        }
        int pageNumber = (page == null || page < 0) ? 0 : page;
        int pageSize = (size == null || size < 1 || size > 50) ? 10 : size;
        return itemService.search(title, itemType, null, onlyAvailable, null, "title", "asc", pageNumber, pageSize)
                .content();
    }

    @QueryMapping
    public ItemResponse item(@Argument Long id) {
        return itemService.getById(id);
    }

    @QueryMapping
    public List<TopItemResponse> topBorrowed(@Argument Integer limit) {
        int max = (limit == null || limit < 1 || limit > 20) ? 5 : limit;
        return itemService.topBorrowed(max);
    }
}
