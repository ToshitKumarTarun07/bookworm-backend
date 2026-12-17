package com.bookworm.catalog.service;

import com.bookworm.catalog.dto.AuthorDetailDto;
import com.bookworm.catalog.dto.AuthorDto;
import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.dto.CategoryDto;
import com.bookworm.catalog.dto.PublisherDto;
import com.bookworm.catalog.entity.Author;
import com.bookworm.catalog.mapper.BookMapper;
import com.bookworm.catalog.repository.AuthorRepository;
import com.bookworm.catalog.repository.BookRepository;
import com.bookworm.catalog.repository.CategoryRepository;
import com.bookworm.catalog.repository.PublisherRepository;
import com.bookworm.common.ApiException;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class CatalogService {

    private final CategoryRepository categories;
    private final AuthorRepository authors;
    private final PublisherRepository publishers;
    private final BookRepository books;
    private final BookMapper mapper;

    public List<CategoryDto> categories() {
        return categories.findAllWithCounts();
    }

    public List<AuthorDto> authors() {
        return authors.findAll(Sort.by("name")).stream().map(mapper::toDto).toList();
    }

    public AuthorDetailDto author(Long id) {
        Author a = authors.findById(id).orElseThrow(() -> ApiException.notFound("AUTHOR_NOT_FOUND", "Author not found"));
        List<BookSummaryDto> list = books.findByAuthorIdOrderByTitleAsc(id).stream().map(mapper::toSummary).toList();
        return new AuthorDetailDto(a.getId(), a.getName(), a.getBio(), a.getPhotoUrl(), list);
    }

    public List<PublisherDto> publishers() {
        return publishers.findAll(Sort.by("name")).stream().map(mapper::toDto).toList();
    }

    public List<BookSummaryDto> publisherBooks(Long id) {
        if (!publishers.existsById(id)) {
            throw ApiException.notFound("PUBLISHER_NOT_FOUND", "Publisher not found");
        }
        return books.findByPublisherIdOrderByTitleAsc(id).stream().map(mapper::toSummary).toList();
    }
}
