package com.habaripay.psp.transaction;

import com.habaripay.psp.common.PageResponse;
import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/transactions")
public class TransactionController {

    private final TransactionService service;

    public TransactionController(TransactionService service) {
        this.service = service;
    }

    @PostMapping("/card")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createCardTransaction(@Valid @RequestBody CardTransactionRequest request) {
        return service.createCardTransaction(request);
    }

    @PostMapping("/virtual-account")
    @ResponseStatus(HttpStatus.CREATED)
    public TransactionResponse createVirtualAccountTransaction(@Valid @RequestBody VirtualAccountTransactionRequest request) {
        return service.createVirtualAccountTransaction(request);
    }

    @GetMapping
    public PageResponse<TransactionResponse> list(
            @RequestParam(required = false) TransactionStatus status,
            @RequestParam(required = false) PaymentChannel channel,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        return service.list(status, channel, page, size);
    }

    @GetMapping("/{reference}")
    public TransactionResponse get(@PathVariable String reference) {
        return service.get(reference);
    }
}
