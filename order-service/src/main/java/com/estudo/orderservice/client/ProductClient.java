package com.estudo.orderservice.client;

import com.estudo.orderservice.dto.ProductResponse;
import com.estudo.orderservice.exception.ProductIntegrationException;
import com.estudo.orderservice.exception.ProductIntegrationException.Reason;
import feign.FeignException;
import feign.RetryableException;
import org.springframework.stereotype.Component;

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
                throw new ProductIntegrationException(Reason.INVALID_RESPONSE, "Invalid product response", null);
            }
            return response;
        } catch (FeignException.NotFound ex) {
            throw new ProductIntegrationException(Reason.PRODUCT_NOT_FOUND, "Product not found: " + id, ex);
        } catch (FeignException.ServiceUnavailable ex) {
            throw new ProductIntegrationException(Reason.SERVICE_UNAVAILABLE, "Product service unavailable", ex);
        } catch (RetryableException ex) {
            Reason reason = ex.status() < 0 || ex.status() == 503
                    ? Reason.SERVICE_UNAVAILABLE : Reason.REQUEST_FAILED;
            throw new ProductIntegrationException(reason, "Product service communication failed", ex);
        } catch (FeignException ex) {
            throw new ProductIntegrationException(Reason.REQUEST_FAILED, "Product service request failed", ex);
        }
    }
}
