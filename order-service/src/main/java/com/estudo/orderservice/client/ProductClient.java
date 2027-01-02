package com.estudo.orderservice.client;

import com.estudo.orderservice.dto.ProductResponse;
import com.estudo.orderservice.exception.ProductIntegrationException;
import com.estudo.orderservice.exception.ProductIntegrationException.Reason;
import feign.FeignException;
import feign.RetryableException;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import io.github.resilience4j.circuitbreaker.CircuitBreaker;
import io.github.resilience4j.retry.Retry;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Component;

import java.net.SocketTimeoutException;
import java.net.http.HttpTimeoutException;

@Component
public class ProductClient {
    private final ProductFeignClient feignClient;

    private final Retry productReadRetry;
    private final CircuitBreaker productCircuitBreaker;

    public ProductClient(ProductFeignClient feignClient,
                         @Qualifier("productReadRetry") Retry productReadRetry,
                         @Qualifier("productCircuitBreaker") CircuitBreaker productCircuitBreaker) {
        this.feignClient = feignClient;
        this.productReadRetry = productReadRetry;
        this.productCircuitBreaker = productCircuitBreaker;
    }

    public ProductResponse findById(long id) {
        try {
            // Record one final outcome per lookup, after retry has finished.
            ProductResponse response = productCircuitBreaker.executeSupplier(
                    () -> productReadRetry.executeSupplier(() -> feignClient.findById(id)));
            if (response == null || response.id() != id || response.name() == null || response.price() == null) {
                throw new ProductIntegrationException(Reason.INVALID_RESPONSE, "Invalid product response", null);
            }
            return response;
        } catch (CallNotPermittedException ex) {
            throw new ProductIntegrationException(Reason.CIRCUIT_OPEN,
                    "Product service temporarily blocked after repeated failures", ex);
        } catch (FeignException.NotFound ex) {
            throw new ProductIntegrationException(Reason.PRODUCT_NOT_FOUND, "Product not found: " + id, ex);
        } catch (FeignException.ServiceUnavailable ex) {
            throw new ProductIntegrationException(Reason.SERVICE_UNAVAILABLE, "Product service unavailable", ex);
        } catch (RetryableException ex) {
            if (isTimeout(ex) || ex.status() == 504) {
                throw new ProductIntegrationException(Reason.TIMEOUT,
                        "Product service communication timed out", ex);
            }
            Reason reason = ex.status() < 0 || ex.status() == 503
                    ? Reason.SERVICE_UNAVAILABLE : Reason.REQUEST_FAILED;
            throw new ProductIntegrationException(reason, "Product service communication failed", ex);
        } catch (FeignException.GatewayTimeout ex) {
            throw new ProductIntegrationException(Reason.TIMEOUT,
                    "Product service returned a gateway timeout", ex);
        } catch (FeignException ex) {
            throw new ProductIntegrationException(Reason.REQUEST_FAILED, "Product service request failed", ex);
        }
    }

    private boolean isTimeout(Throwable exception) {
        Throwable current = exception;
        while (current != null) {
            if (current instanceof SocketTimeoutException || current instanceof HttpTimeoutException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }
}
