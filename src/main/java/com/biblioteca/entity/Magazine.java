package com.biblioteca.entity;

import jakarta.persistence.*;

@Entity
@DiscriminatorValue("MAGAZINE")
public class Magazine extends Item {

    private Integer issueNumber;

    private String issn;

    public Integer getIssueNumber() {
        return issueNumber;
    }

    public void setIssueNumber(Integer issueNumber) {
        this.issueNumber = issueNumber;
    }

    public String getIssn() {
        return issn;
    }

    public void setIssn(String issn) {
        this.issn = issn;
    }

}
