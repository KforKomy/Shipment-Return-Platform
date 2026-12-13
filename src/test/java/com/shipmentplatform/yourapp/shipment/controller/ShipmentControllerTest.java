package com.shipmentplatform.yourapp.shipment.controller;

import com.shipmentplatform.yourapp.common.PagedResponse;
import com.shipmentplatform.yourapp.common.exception.BadRequestException;
import com.shipmentplatform.yourapp.common.exception.ResourceNotFoundException;
import com.shipmentplatform.yourapp.security.AuthRateLimitFilter;
import com.shipmentplatform.yourapp.security.JwtService;
import com.shipmentplatform.yourapp.shipment.dto.ConsolidateShipmentResponse;
import com.shipmentplatform.yourapp.shipment.dto.CreateShipmentResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShipmentDetailResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShipmentSummaryResponse;
import com.shipmentplatform.yourapp.shipment.dto.ShippingLabelResponse;
import com.shipmentplatform.yourapp.shipment.model.ShipmentStatus;
import com.shipmentplatform.yourapp.shipment.service.ShipmentService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ShipmentController.class)
@AutoConfigureMockMvc(addFilters = false)
class ShipmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ShipmentService shipmentService;

    @MockitoBean
    private JwtService jwtService;

    @MockitoBean
    private AuthRateLimitFilter authRateLimitFilter;

    @Test
    void createShipmentReturns201() throws Exception {
        CreateShipmentResponse response = CreateShipmentResponse.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .status(ShipmentStatus.LABEL_CREATED)
                .totalWeightKg(new BigDecimal("1.20"))
                .totalCost(new BigDecimal("39.78"))
                .isConsolidated(false)
                .build();

        when(shipmentService.createShipment(any())).thenReturn(response);

        String body = """
                {
                  "quoteId": "q_101",
                  "senderAddressId": 12,
                  "recipientAddressId": 45,
                  "carrierCode": "DHL_SIM",
                  "serviceCode": "EXPRESS_NEXT_DAY",
                  "optionalServices": ["INSURANCE"],
                  "parcels": [
                    {
                      "description": "Mechanical Keyboard",
                      "sku": "KB-87",
                      "quantity": 1,
                      "weightKg": 1.2,
                      "lengthCm": 36,
                      "widthCm": 15,
                      "heightCm": 5,
                      "declaredValue": 120.00
                    }
                  ]
                }
                """;

        mockMvc.perform(post("/api/v1/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.shipmentId").value(5001))
                .andExpect(jsonPath("$.data.trackingNumber").value("TRK-DHL-5001"))
                .andExpect(jsonPath("$.data.status").value("LABEL_CREATED"))
                .andExpect(jsonPath("$.data.isConsolidated").value(false));
    }

    @Test
    void createShipmentValidationErrorReturns400() throws Exception {
        String invalidBody = """
                {
                  "senderAddressId": 12,
                  "carrierCode": "DHL_SIM",
                  "serviceCode": "EXPRESS_NEXT_DAY",
                  "parcels": []
                }
                """;

        mockMvc.perform(post("/api/v1/shipments")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(invalidBody))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(400));
    }

    @Test
    void consolidateShipmentsReturns201() throws Exception {
        ConsolidateShipmentResponse response = ConsolidateShipmentResponse.builder()
                .masterShipmentId(6001L)
                .masterTrackingNumber("TRK-BUNDLE-6001")
                .isConsolidated(true)
                .childCount(3)
                .aggregatedWeightKg(new BigDecimal("14.80"))
                .discountedBundleCost(new BigDecimal("62.50"))
                .build();

        when(shipmentService.consolidateShipments(any())).thenReturn(response);

        String body = """
                {
                  "bundleName": "Cairo North Daily Batch #4",
                  "senderAddressId": 12,
                  "destinationHubAddressId": 88,
                  "carrierCode": "DHL_SIM",
                  "serviceCode": "STANDARD_GROUND",
                  "childShipmentIds": [5001, 5002, 5003]
                }
                """;

        mockMvc.perform(post("/api/v1/shipments/consolidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.statusCode").value(201))
                .andExpect(jsonPath("$.data.masterShipmentId").value(6001))
                .andExpect(jsonPath("$.data.masterTrackingNumber").value("TRK-BUNDLE-6001"))
                .andExpect(jsonPath("$.data.isConsolidated").value(true))
                .andExpect(jsonPath("$.data.childCount").value(3));
    }

    @Test
    void consolidateShipmentsThrows400OnValidationFailure() throws Exception {
        when(shipmentService.consolidateShipments(any()))
                .thenThrow(new BadRequestException("Child shipment 5002 carrier 'ARAMEX_SIM' does not match bundle carrier 'DHL_SIM'"));

        String body = """
                {
                  "bundleName": "Batch",
                  "senderAddressId": 12,
                  "destinationHubAddressId": 88,
                  "carrierCode": "DHL_SIM",
                  "serviceCode": "STANDARD_GROUND",
                  "childShipmentIds": [5001, 5002]
                }
                """;

        mockMvc.perform(post("/api/v1/shipments/consolidate")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(400));
    }

    @Test
    void listShipmentsSupportsFiltersAndCaseInsensitiveLimit() throws Exception {
        PagedResponse<ShipmentSummaryResponse> paged = PagedResponse.<ShipmentSummaryResponse>builder()
                .items(List.of(ShipmentSummaryResponse.builder()
                        .shipmentId(5001L)
                        .trackingNumber("TRK-DHL-5001")
                        .carrierCode("DHL_SIM")
                        .status(ShipmentStatus.LABEL_CREATED)
                        .isConsolidated(false)
                        .createdAt(Instant.now())
                        .build()))
                .page(0)
                .limit(5)
                .totalItems(1)
                .totalPages(1)
                .build();

        when(shipmentService.listShipments(ShipmentStatus.LABEL_CREATED, "DHL_SIM", 0, 5))
                .thenReturn(paged);

        mockMvc.perform(get("/api/v1/shipments")
                        .param("status", "LABEL_CREATED")
                        .param("carrierCode", "DHL_SIM")
                        .param("page", "0")
                        .param("Limit", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.statusCode").value(200))
                .andExpect(jsonPath("$.data.items[0].shipmentId").value(5001))
                .andExpect(jsonPath("$.data.limit").value(5));
    }

    @Test
    void getShipmentDetailsReturns200AndCompositeTree() throws Exception {
        ShipmentDetailResponse detail = ShipmentDetailResponse.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .carrierCode("DHL_SIM")
                .serviceCode("EXPRESS_NEXT_DAY")
                .status(ShipmentStatus.LABEL_CREATED)
                .isConsolidated(false)
                .costBreakdown(ShipmentDetailResponse.CostBreakdown.builder()
                        .baseCost(new BigDecimal("15.00"))
                        .weightAndDistanceCost(new BigDecimal("5.00"))
                        .optionalServicesCost(new BigDecimal("3.00"))
                        .totalCost(new BigDecimal("23.00"))
                        .currency("EGP")
                        .build())
                .compositeTree(ShipmentDetailResponse.CompositeNodeResponse.builder()
                        .name("TRK-DHL-5001")
                        .composite(true)
                        .parcelCount(1)
                        .totalWeightKg(new BigDecimal("1.20"))
                        .children(List.of())
                        .build())
                .build();

        when(shipmentService.getShipmentDetails(5001L)).thenReturn(detail);

        mockMvc.perform(get("/api/v1/shipments/5001"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shipmentId").value(5001))
                .andExpect(jsonPath("$.data.costBreakdown.totalCost").value(23.00))
                .andExpect(jsonPath("$.data.compositeTree.parcelCount").value(1));
    }

    @Test
    void getShipmentDetailsReturns404WhenNotFound() throws Exception {
        when(shipmentService.getShipmentDetails(9999L))
                .thenThrow(new ResourceNotFoundException("Shipment not found with id: 9999"));

        mockMvc.perform(get("/api/v1/shipments/9999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.statusCode").value(404));
    }

    @Test
    void generateLabelReturns200() throws Exception {
        ShippingLabelResponse label = ShippingLabelResponse.builder()
                .shipmentId(5001L)
                .trackingNumber("TRK-DHL-5001")
                .carrierFormat("DHL_4X6_THERMAL")
                .barcodeData("|| ||| | |||| 5001")
                .routingCode("CAI-DXB-1")
                .labelPayload("^XA^FO50,50^ADN,36,20^FDTRK-DHL-5001^FS^XZ")
                .build();

        when(shipmentService.generateLabel(eq(5001L), eq("ZPL"))).thenReturn(label);

        mockMvc.perform(post("/api/v1/shipments/5001/label")
                        .param("format", "ZPL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.shipmentId").value(5001))
                .andExpect(jsonPath("$.data.carrierFormat").value("DHL_4X6_THERMAL"));
    }

    @Test
    void generateLabelReturns404WhenMissing() throws Exception {
        when(shipmentService.generateLabel(eq(9999L), any()))
                .thenThrow(new ResourceNotFoundException("Shipment not found with id: 9999"));

        mockMvc.perform(post("/api/v1/shipments/9999/label"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.statusCode").value(404));
    }
}
