package com.algaworks.algashop.product.catalog.presentation;

import com.algaworks.algashop.product.catalog.application.PageModel;
import com.algaworks.algashop.product.catalog.application.category.management.CategoryInput;
import com.algaworks.algashop.product.catalog.application.category.management.CategoryManagementApplicationService;
import com.algaworks.algashop.product.catalog.application.category.query.CategoryDetailOutput;
import com.algaworks.algashop.product.catalog.application.category.query.CategoryFilter;
import com.algaworks.algashop.product.catalog.application.category.query.CategoryQueryService;
import com.algaworks.algashop.product.catalog.infrastructure.security.SecurityAnnotations;
import com.algaworks.algashop.product.catalog.infrastructure.security.SecurityAnnotations.CanReadCategory;
import com.algaworks.algashop.product.catalog.infrastructure.security.SecurityAnnotations.CanWriteCategory;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.context.request.WebRequest;

import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/categories")
@RequiredArgsConstructor
public class CategoryController {

    private final CategoryQueryService categoryQueryService;
    private final CategoryManagementApplicationService categoryManagementApplicationService;

    @GetMapping
    @CanReadCategory
    public ResponseEntity<PageModel<CategoryDetailOutput>> filter(CategoryFilter filter, final WebRequest request) {
        if (!filter.isCacheable()) {
            final PageModel<CategoryDetailOutput> pages = categoryQueryService.filter(filter);
            return ResponseEntity.ok(pages);
        }

        final OffsetDateTime lastModified = categoryQueryService.lastModified();

        if (request.checkNotModified(lastModified.toInstant().toEpochMilli())) {
            return ResponseEntity.status(HttpStatus.NOT_MODIFIED).build();
        }

        final PageModel<CategoryDetailOutput> pages = categoryQueryService.filter(filter);

        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)))
                .lastModified(lastModified.toInstant())
                .body(pages);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @CanWriteCategory
    public CategoryDetailOutput create(@RequestBody @Valid CategoryInput input) {
        UUID categoryId = categoryManagementApplicationService.create(input);
        return categoryQueryService.findById(categoryId);
    }

    @GetMapping("/{categoryId}")
    @CanReadCategory
    public ResponseEntity<CategoryDetailOutput> findById(@PathVariable UUID categoryId) {
        final CategoryDetailOutput category = categoryQueryService.findById(categoryId);
        return ResponseEntity.ok()
                .cacheControl(CacheControl.maxAge(Duration.ofMinutes(5)).cachePublic())
                .eTag("category:id:id" + category.getId() + ":v:" + category.getVersion())
                .lastModified(category.getUpdateAt().toInstant())
                .body(category);
    }

    @PutMapping("/{categoryId}")
    @CanWriteCategory
    public CategoryDetailOutput update(
            @PathVariable UUID categoryId,
            @RequestBody @Valid CategoryInput input) {
        categoryManagementApplicationService.update(categoryId, input);
        return categoryQueryService.findById(categoryId);
    }

    @DeleteMapping("/{categoryId}")
    @CanWriteCategory
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void disable(@PathVariable UUID categoryId) {
        categoryManagementApplicationService.disable(categoryId);
    }
}