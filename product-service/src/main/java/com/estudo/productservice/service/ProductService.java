package com.estudo.productservice.service;

import com.estudo.productservice.dto.ProductPage;
import com.estudo.productservice.dto.ProductResponse;
import com.estudo.productservice.exception.ProductNotFoundException;
import com.estudo.productservice.mapper.ProductMapper;
import com.estudo.productservice.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {
    private final ProductRepository repository;
    private final ProductMapper mapper;

    public ProductService(ProductRepository repository, ProductMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    public ProductResponse findById(long id) {
        return repository.findById(id)
                .map(mapper::toResponse)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    public ProductPage findAll(int page, int size) {
        var pageable = PageRequest.of(page, size, Sort.by("id").ascending());
        return ProductPage.from(repository.findAll(pageable).map(mapper::toResponse));
    }
}
