package com.estudo.orderservice.client;

import com.estudo.orderservice.dto.ProductResponse;
import feign.FeignException;
import feign.RetryableException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
public class ProductClient {
    private final ProductFeignClient feignClient;

    public ProductClient(ProductFeignClient feignClient) {
        this.feignClient = feignClient;
    }

    public ProductResponse findById(long id) {
        try {
            ProductResponse response = feignClient.findById(id);
            if (response == null || response.id() != id || response.name() == null || response.price() == null) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Invalid product response");
            }
            return response;
        } catch (FeignException.NotFound ex) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found: " + id, ex);
        } catch (RetryableException ex) {
            if (ex.status() < 0 || ex.status() == 503) {
                throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service unavailable", ex);
            }
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product service request failed", ex);
        } catch (FeignException.ServiceUnavailable ex) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Product service unavailable", ex);
        } catch (FeignException ex) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Product service request failed", ex);
        }
    }
}
