package com.bookworm.catalog.mapper;

import com.bookworm.catalog.dto.AuthorDto;
import com.bookworm.catalog.dto.BookDetailDto;
import com.bookworm.catalog.dto.BookSummaryDto;
import com.bookworm.catalog.dto.PublisherDto;
import com.bookworm.catalog.entity.Author;
import com.bookworm.catalog.entity.Book;
import com.bookworm.catalog.entity.Publisher;
import com.bookworm.catalog.entity.Tag;
import com.bookworm.common.DeliveryDateCalculator;
import java.util.List;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.springframework.beans.factory.annotation.Autowired;

@Mapper(componentModel = "spring")
public abstract class BookMapper {

    @Autowired
    protected DeliveryDateCalculator deliveryDates;

    @Mapping(target = "authorId", source = "author.id")
    @Mapping(target = "authorName", source = "author.name")
    @Mapping(target = "publisherId", source = "publisher.id")
    @Mapping(target = "publisherName", source = "publisher.name")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "format", expression = "java(book.getFormat().name())")
    @Mapping(target = "inStock", expression = "java(book.getStock() > 0)")
    @Mapping(target = "estimatedDeliveryDate", expression = "java(deliveryDates.estimate(book.getDeliveryDays()))")
    public abstract BookSummaryDto toSummary(Book book);

    @Mapping(target = "author", source = "author")
    @Mapping(target = "categoryId", source = "category.id")
    @Mapping(target = "categoryName", source = "category.name")
    @Mapping(target = "format", expression = "java(book.getFormat().name())")
    @Mapping(target = "estimatedDeliveryDate", expression = "java(deliveryDates.estimate(book.getDeliveryDays()))")
    public abstract BookDetailDto toDetail(Book book);

    public abstract AuthorDto toDto(Author author);

    public abstract PublisherDto toDto(Publisher publisher);

    protected BookDetailDto.AuthorSummary toAuthorSummary(Author a) {
        return new BookDetailDto.AuthorSummary(a.getId(), a.getName(), a.getBio(), a.getPhotoUrl());
    }

    protected List<String> tagNames(java.util.Set<Tag> tags) {
        return tags.stream().map(Tag::getName).sorted().toList();
    }
}
