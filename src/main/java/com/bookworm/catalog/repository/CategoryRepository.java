package com.bookworm.catalog.repository;

import com.bookworm.catalog.dto.CategoryDto;
import com.bookworm.catalog.entity.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    /** One grouped query for all counts, instead of a count per category. */
    @Query("""
            select new com.bookworm.catalog.dto.CategoryDto(c.id, c.name, count(b))
            from Category c left join Book b on b.category = c
            group by c.id, c.name, c.sortOrder
            order by c.sortOrder
            """)
    List<CategoryDto> findAllWithCounts();
}
