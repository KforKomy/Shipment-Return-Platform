package com.shipmentplatform.yourapp.quote.controller;

import com.shipmentplatform.yourapp.common.dto.ApiResponse;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareRequest;
import com.shipmentplatform.yourapp.quote.dto.QuoteCompareResponse;
import com.shipmentplatform.yourapp.quote.service.QuoteComparisonService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/quotes")
public class QuoteController {

    private final QuoteComparisonService quoteService;

    public QuoteController(QuoteComparisonService quoteService) { this.quoteService = quoteService; }

    /** 2.3 - MERCHANT, ADMIN. */
    @PostMapping("/compare")
    @PreAuthorize("hasAnyRole('MERCHANT','ADMIN')")
    public ResponseEntity<ApiResponse<QuoteCompareResponse>> compare(
            @Valid @RequestBody QuoteCompareRequest request, Authentication auth) {
        return ResponseEntity.ok(ApiResponse.ok("Quotes compared successfully",
                quoteService.compare(request, currentUserId(auth))));
    }

    /**
     * The JWT filter stores an AuthenticatedUser record as principal. I haven't seen that class, so read
     * userId / email / id from it reflectively. TODO: replace with the real accessor, e.g. ((AuthenticatedUser) auth.getPrincipal()).userId()
     */
    private static String currentUserId(Authentication auth) {
        Object p = auth.getPrincipal();
        if (p != null && p.getClass().isRecord()) {
            for (String wanted : new String[]{"userId", "email", "id"}) {
                for (var c : p.getClass().getRecordComponents()) {
                    if (c.getName().equals(wanted)) {
                        try {
                            Object v = c.getAccessor().invoke(p);
                            if (v != null) return v.toString();
                        } catch (ReflectiveOperationException ignored) { }
                    }
                }
            }
        }
        return auth.getName();
    }
}
