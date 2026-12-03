
package com.threads.backend.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.threads.backend.dto.CashfreeCreateOrderRequestDTO;
import com.threads.backend.dto.CashfreeCreateOrderResponseDTO;
import com.threads.backend.dto.CashfreeOrderStatusResponseDTO;
import com.threads.backend.dto.CashfreePaymentResponseDTO;
import com.threads.backend.exception.CashfreeServiceException;

@Service
public class CashfreeService {

    private static final Logger logger =
            LoggerFactory.getLogger(CashfreeService.class);

    private final RestClient cashfreeRestClient;

    public CashfreeService(RestClient cashfreeRestClient) {
        this.cashfreeRestClient = cashfreeRestClient;
    }

    // Creates a payment order with Cashfree.
    public CashfreeCreateOrderResponseDTO createOrder(
            CashfreeCreateOrderRequestDTO request) {
        try {
            CashfreeCreateOrderResponseDTO response = cashfreeRestClient
                    .post()
                    .uri("/orders")
                    .body(request)
                    .retrieve()
                    .body(CashfreeCreateOrderResponseDTO.class);

            if (response == null
                    || response.paymentSessionId() == null
                    || response.paymentSessionId().isBlank()) {
                throw new CashfreeServiceException(
                        "Cashfree returned an invalid order response",
                        HttpStatus.BAD_GATEWAY);
            }

            return response;

        } catch (RestClientResponseException exception) {
            logger.error(
                    "Cashfree order creation failed with status {}",
                    exception.getStatusCode());

            throw new CashfreeServiceException(
                    "Unable to create Cashfree payment order",
                    HttpStatus.BAD_GATEWAY,
                    exception);

        } catch (RestClientException exception) {
            logger.error("Unable to communicate with Cashfree", exception);

            throw new CashfreeServiceException(
                    "Cashfree payment service is temporarily unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    exception);
        }
    }

    // Retrieves a Cashfree order and its current status.
    public CashfreeOrderStatusResponseDTO getOrder(String orderNumber) {
        try {
            CashfreeOrderStatusResponseDTO response = cashfreeRestClient
                    .get()
                    .uri("/orders/{orderId}", orderNumber)
                    .retrieve()
                    .body(CashfreeOrderStatusResponseDTO.class);

            if (response == null
                    || response.orderId() == null
                    || response.orderId().isBlank()
                    || response.orderStatus() == null
                    || response.orderStatus().isBlank()) {
                throw new CashfreeServiceException(
                        "Cashfree returned an invalid order response",
                        HttpStatus.BAD_GATEWAY);
            }

            return response;

        } catch (RestClientResponseException exception) {
            logger.error(
                    "Cashfree order retrieval failed with status {}",
                    exception.getStatusCode());

            throw new CashfreeServiceException(
                    "Unable to retrieve Cashfree order details",
                    HttpStatus.BAD_GATEWAY,
                    exception);

        } catch (RestClientException exception) {
            logger.error("Unable to communicate with Cashfree", exception);

            throw new CashfreeServiceException(
                    "Cashfree payment service is temporarily unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    exception);
        }
    }

    // Retrieves all payment attempts for a Cashfree order.
    public List<CashfreePaymentResponseDTO> getPaymentsForOrder(
            String orderNumber) {
        try {
            List<CashfreePaymentResponseDTO> payments = cashfreeRestClient
                    .get()
                    .uri("/orders/{orderId}/payments", orderNumber)
                    .retrieve()
                    .body(new ParameterizedTypeReference<
                            List<CashfreePaymentResponseDTO>>() {});

            List<CashfreePaymentResponseDTO> result =
                    payments == null ? List.of() : List.copyOf(payments);

            // Logs payment details for troubleshooting Cashfree verification.
            result.forEach(payment -> logger.info(
                    "Cashfree payment diagnostic: order={}, paymentId={}, status={}, amount={}, currency={}, captured={}, paymentTime={}",
                    payment.orderId(),
                    payment.cfPaymentId(),
                    payment.paymentStatus(),
                    payment.paymentAmount(),
                    payment.paymentCurrency(),
                    payment.captured(),
                    payment.paymentTime()));

            return result;

        } catch (RestClientResponseException exception) {
            logger.error(
                    "Cashfree payment retrieval failed with status {}",
                    exception.getStatusCode());

            throw new CashfreeServiceException(
                    "Unable to retrieve Cashfree payment details",
                    HttpStatus.BAD_GATEWAY,
                    exception);

        } catch (RestClientException exception) {
            logger.error("Unable to communicate with Cashfree", exception);

            throw new CashfreeServiceException(
                    "Cashfree payment service is temporarily unavailable",
                    HttpStatus.SERVICE_UNAVAILABLE,
                    exception);
        }
    }
}
