# Multi-Carrier Parcel Shipping & Returns Platform — REST API Specification

**Tech Stack:** Spring Boot (Backend) + React (Frontend)

**Project Reference:** Design Patterns Projects 2026 — Option 2

This document provides the complete REST API specification covering all six core functional modules, mapped directly to Gang of Four (GoF) design patterns to avoid hard-coded carrier logic.

## Global API Conventions

* **Base URL:** `/api/v1`

* **Authentication Header:** `Authorization: Bearer <jwt_token>` (Required on all endpoints except `/auth/register`, `/auth/login`, and public tracking).

* **Supported Roles:** `MERCHANT`, `DISPATCHER`, `CUSTOMER`, `ADMIN`

### Standard Response Envelope (`200`, `201`)

```
{
  "success": true,
  "statusCode": 200,
  "message": "Operation completed successfully",
  "data": { ... },
  "timestamp": "2026-12-04T18:15:00Z"
}

```

### Standard Error Envelope (`400`, `401`, `403`, `404`, `409`, `422`)

```
{
  "success": false,
  "statusCode": 400,
  "message": "Validation failed",
  "errors": ["Weight must be greater than 0.01 kg"],
  "timestamp": "2026-12-04T18:15:00Z"
}

```

## 1. User Accounts & Address Book

### 1.1 Register User

* **Method & Path:** `POST /api/v1/auth/register`

* **Access:** Public

* **Request Body:**

```
{
  "fullName": "Omar Ahmed",
  "email": "omar@store.com",
  "password": "Password123!",
  "role": "MERCHANT",
  "companyName": "Nile Gadgets"
}

```

* **Responses:**

  * `201 Created`:

    ```
    {
      "success": true,
      "statusCode": 201,
      "data": {
        "userId": 101,
        "email": "omar@store.com",
        "role": "MERCHANT"
      }
    }
    
    ```

  * `409 Conflict`: Email already registered.

### 1.2 Login

* **Method & Path:** `POST /api/v1/auth/login`

* **Access:** Public

* **Request Body:**

```
{
  "email": "omar@store.com",
  "password": "Password123!"
}

```

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": {
        "accessToken": "eyJhbGciOiJIUzI1Ni...",
        "user": {
          "id": 101,
          "fullName": "Omar Ahmed",
          "role": "MERCHANT"
        }
      }
    }
    
    ```

  * `401 Unauthorized`: Invalid credentials.

### 1.3 Create Address in Address Book

* **Method & Path:** `POST /api/v1/addresses`

* **Access:** `MERCHANT`, `CUSTOMER`, `ADMIN`

* **Request Body:**

```
{
  "label": "Main Warehouse",
  "contactName": "Omar Ahmed",
  "phone": "+201001234567",
  "street": "15 Tahrir St",
  "city": "Cairo",
  "postalCode": "11511",
  "country": "EG",
  "addressType": "SENDER"
}

```

* **Responses:**

  * `201 Created`: Returns the created address object with its generated `addressId`.

### 1.4 List User Addresses

* **Method & Path:** `GET /api/v1/addresses`

* **Access:** Authenticated

* **Query Parameters:**

  * `type` (optional): `SENDER` | `RECIPIENT`

  * `search` (optional): Filter by city or contact name

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": [
        {
          "addressId": 12,
          "label": "Main Warehouse",
          "contactName": "Omar Ahmed",
          "city": "Cairo",
          "country": "EG",
          "addressType": "SENDER"
        }
      ]
    }
    
    ```

### 1.5 Update / Delete Address

* **Method & Path:** `PATCH /api/v1/addresses/{addressId}` and `DELETE /api/v1/addresses/{addressId}`

* **Access:** Authenticated (Owner or `ADMIN`)

* **Path Parameters:**

  * `addressId` (`Long`): Unique identifier of the address

* **Request Body (`PATCH`):** Partial or full schema of `POST /api/v1/addresses`

* **Responses:**

  * `200 OK`: Updated address object (`PATCH`)

  * `204 No Content`: Address deleted (`DELETE`)

  * `403 Forbidden`: User does not own the address

## 2. Courier Services & Rate Comparison

> **Design Patterns:** **Abstract Factory / Factory Method** for carrier adapters, **Strategy** for pricing rules, and **Decorator** for optional add-on services (insurance, signature, fragile handling).

### 2.1 List Active Carriers & Service Tiers

* **Method & Path:** `GET /api/v1/carriers`

* **Access:** Authenticated

* **Query Parameters:**

  * `activeOnly` (`boolean`, default `true`)

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": [
        {
          "carrierCode": "DHL_SIM",
          "carrierName": "DHL Express Simulator",
          "services": [
            { "serviceCode": "EXPRESS_NEXT_DAY", "name": "Next Day Air", "maxWeightKg": 30.0 },
            { "serviceCode": "STANDARD_GROUND", "name": "Ground Economy", "maxWeightKg": 70.0 }
          ]
        },
        {
          "carrierCode": "ARAMEX_SIM",
          "carrierName": "Aramex Local Simulator",
          "services": [
            { "serviceCode": "SAME_DAY", "name": "Same Day City", "maxWeightKg": 15.0 }
          ]
        }
      ]
    }
    
    ```

### 2.2 Add or Update Carrier Service (Admin)

* **Method & Path:** `POST /api/v1/carriers/{carrierCode}/services`

* **Access:** `ADMIN`

* **Path Parameters:**

  * `carrierCode` (`String`, e.g., `DHL_SIM`)

* **Request Body:**

```
{
  "serviceCode": "PRIORITY_2DAY",
  "name": "Priority 2-Day",
  "baseRate": 10.00,
  "perKgRate": 2.50,
  "perKmRate": 0.05,
  "maxWeightKg": 50.0,
  "estimatedDays": 2
}

```

* **Responses:**

  * `201 Created`: Service tier added to carrier catalog.

  * `403 Forbidden`: Non-admin access attempted.

### 2.3 Calculate & Compare Quotes Across Carriers

* **Method & Path:** `POST /api/v1/quotes/compare`

* **Access:** `MERCHANT`, `ADMIN`

* **Description:** Evaluates and compares shipping quotes exclusively across the specific carriers and carrier-specific service tiers provided in `carrierOptions`. Each requested `(carrierCode, serviceCode)` pair is resolved via the **Abstract Factory** (`CarrierAdapterFactory`), priced via its **Strategy** (`PricingStrategy`), and wrapped with the requested **Decorators** (`optionalServices`).

* **Request Body:**

```
{
  "originAddressId": 12,
  "destinationAddressId": 45,
  "distanceKm": 220.5,
  "packages": [
    {
      "weightKg": 2.5,
      "lengthCm": 30,
      "widthCm": 20,
      "heightCm": 15
    }
  ],
  "carrierOptions": [
    {
      "carrierCode": "DHL_SIM",
      "serviceCodes": ["EXPRESS_NEXT_DAY", "STANDARD_GROUND"]
    },
    {
      "carrierCode": "ARAMEX_SIM",
      "serviceCodes": ["SAME_DAY"]
    }
  ],
  "optionalServices": ["INSURANCE", "SIGNATURE_REQUIRED", "FRAGILE_HANDLING"]
}

```

* **Field Constraints:**

  * `carrierOptions` *(array, required, min 1)*: List of carriers and their specific service codes to compare.

    * `carrierCode` *(string, required)*: Identifier of a registered carrier (e.g., `DHL_SIM`, `ARAMEX_SIM`).

    * `serviceCodes` *(array of strings, required, min 1)*: One or more service codes belonging specifically to that `carrierCode`.

  * `optionalServices` *(array of strings, optional)*: Add-on decorators applied uniformly across each evaluated quote (`INSURANCE`, `SIGNATURE_REQUIRED`, `FRAGILE_HANDLING`).

* **Responses:**

  * `200 OK` (Comparison Quotes Calculated, sorted by `totalPrice` ascending):

    ```
    {
      "success": true,
      "statusCode": 200,
      "message": "Quotes compared successfully",
      "data": {
        "quoteSessionId": "qt_98a7bc",
        "totalPackages": 1,
        "totalWeightKg": 2.5,
        "quotes": [
          {
            "quoteId": "q_101",
            "carrierCode": "DHL_SIM",
            "carrierName": "DHL Express Simulator",
            "serviceCode": "STANDARD_GROUND",
            "serviceName": "Ground Economy",
            "estimatedDeliveryDays": 3,
            "breakdown": {
              "baseCost": 10.00,
              "weightAndDistanceCost": 12.50,
              "optionalServicesCost": 7.50,
              "totalPrice": 30.00,
              "currency": "USD"
            }
          },
          {
            "quoteId": "q_102",
            "carrierCode": "ARAMEX_SIM",
            "carrierName": "Aramex Local Simulator",
            "serviceCode": "SAME_DAY",
            "serviceName": "Same Day City",
            "estimatedDeliveryDays": 0,
            "breakdown": {
              "baseCost": 14.00,
              "weightAndDistanceCost": 15.00,
              "optionalServicesCost": 6.00,
              "totalPrice": 35.00,
              "currency": "USD"
            }
          },
          {
            "quoteId": "q_103",
            "carrierCode": "DHL_SIM",
            "carrierName": "DHL Express Simulator",
            "serviceCode": "EXPRESS_NEXT_DAY",
            "serviceName": "Next Day Air",
            "estimatedDeliveryDays": 1,
            "breakdown": {
              "baseCost": 15.00,
              "weightAndDistanceCost": 17.28,
              "optionalServicesCost": 7.50,
              "totalPrice": 39.78,
              "currency": "USD"
            }
          }
        ],
        "unavailableOptions": []
      },
      "timestamp": "2026-12-04T18:30:00Z"
    }
    
    ```

  * `400 Bad Request` (Mismatched Carrier/Service or Empty Options):

    ```
    {
      "success": false,
      "statusCode": 400,
      "message": "Invalid carrier service selection",
      "errors": [
        "Service 'SAME_DAY' is not offered by carrier 'DHL_SIM'"
      ],
      "timestamp": "2026-12-04T18:30:00Z"
    }
    
    ```

## 3. Shipment Creation & Consolidation

> **Design Patterns:** **Composite** for bundling single parcels and nested multi-parcel collections; **Builder** for assembling complex shipment configurations.

### 3.1 Create Single Shipment (Reserve Carrier Service)

* **Method & Path:** `POST /api/v1/shipments`

* **Access:** `MERCHANT`, `ADMIN`

* **Request Body:**

```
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

```

* **Responses:**

  * `201 Created`:

    ```
    {
      "success": true,
      "statusCode": 201,
      "data": {
        "shipmentId": 5001,
        "trackingNumber": "TRK-DHL-884120",
        "status": "LABEL_CREATED",
        "totalWeightKg": 1.2,
        "totalCost": 39.78,
        "isConsolidated": false
      }
    }
    
    ```

### 3.2 Bundle / Consolidate Multiple Shipments or Parcels

* **Method & Path:** `POST /api/v1/shipments/consolidate`

* **Access:** `MERCHANT`, `DISPATCHER`, `ADMIN`

* The Service Code and Carrier Code must be the same as each child Shipment

* **Request Body:**

```
{
  "bundleName": "Cairo North Daily Batch #4",
  "senderAddressId": 12,
  "destinationHubAddressId": 88,
  "carrierCode": "DHL_SIM",
  "serviceCode": "STANDARD_GROUND",
  "childShipmentIds": [5001, 5002, 5003]
}

```

* **Responses:**

  * `201 Created`:

    ```
    {
      "success": true,
      "statusCode": 201,
      "data": {
        "masterShipmentId": 6001,
        "masterTrackingNumber": "TRK-BUNDLE-9901",
        "isConsolidated": true,
        "childCount": 3,
        "aggregatedWeightKg": 14.8,
        "discountedBundleCost": 62.50
      }
    }
    
    ```

  * `400 Bad Request`: Child shipments belong to different carriers or exceed container weight limits.

### 3.3 List & Filter Shipments

* **Method & Path:** `GET /api/v1/shipments`

* **Access:** Authenticated (`MERCHANT` sees own; `CUSTOMER` sees incoming; `DISPATCHER sees own`/ `ADMIN` sees all)

* **Query Parameters:**

  * `status` (optional): `CREATED` | `LABEL_CREATED` | `PICKUP_SCHEDULED` | `IN_TRANSIT` | `OUT_FOR_DELIVERY` | `DELIVERED` | `EXCEPTION` | `RETURNED`

  * `carrierCode` (optional): e.g., `DHL_SIM`

  * `page` (`int`, default `0`)

  * `Limit` (`int`, default `10`)

* **Responses:**

  * `200 OK`: Paginated list of shipment summaries.

### 3.4 Get Shipment Details (Including Composite Tree)

* **Method & Path:** `GET /api/v1/shipments/{shipmentId}`

* **Access:** Authenticated

* **Path Parameters:**

  * `shipmentId` (`Long`)

* **Responses:**

  * `200 OK`: Full shipment details, parcel dimensions, nested child shipments (if consolidated), and itemized pricing.

  * `404 Not Found`: Shipment not found.

  * 401 Unauthorized

### 3.5 Generate / Download Shipping Label

* **Method & Path:** `POST /api/v1/shipments/{shipmentId}/label`

* **Access:** `MERCHANT`, `DISPATCHER`, `ADMIN`

* **Path Parameters:**

  * `shipmentId` (`Long`)

* **Query Parameters:**

  * `format` (optional, default `JSON`): `JSON` | `PDF_BASE64` | `ZPL`

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": {
        "shipmentId": 5001,
        "trackingNumber": "TRK-DHL-884120",
        "carrierFormat": "DHL_4X6_THERMAL",
        "barcodeData": "|| ||| | |||| 884120",
        "routingCode": "CAI-DXB-04",
        "labelPayload": "JVBERi0xLjQKJcOkw7zDtsOf..."
      }
    }
    
    ```

## 4. Pickup & Dispatch Operations

> **Design Patterns:** **Command** pattern to encapsulate schedule, reschedule, and cancel operations, maintaining an undoable operational audit history.

### 4.1 Schedule a Pickup

* **Method & Path:** `POST /api/v1/pickups`

* **Access:** `MERCHANT`, `DISPATCHER`, `ADMIN`

* **Request Body:**

```
{
  "warehouseAddressId": 12,
  "carrierCode": "DHL_SIM",
  "scheduledDate": "2026-12-05",
  "timeWindowStart": "09:00",
  "timeWindowEnd": "13:00",
  "shipmentIds": [5001, 5002]
}

```

* **Responses:**

  * `201 Created`:

    ```
    {
      "success": true,
      "statusCode": 201,
      "data": {
        "pickupId": 301,
        "status": "CONFIRMED",
        "totalBatchWeightKg": 12.4,
      }
    }
    
    ```

  * `400 Bad Request`: Address fails carrier pickup zone validation or batch weight exceeds vehicle capacity.

### 4.2 Reschedule Pickup

* **Method & Path:** `PATCH /api/v1/pickups/{pickupId}/reschedule`

* **Access:** `DISPATCHER`, `MERCHANT`, `ADMIN`

* **Path Parameters:**

  * `pickupId` (`Long`)

* **Request Body:**

```
{
  "newDate": "2026-12-06",
  "newTimeWindowStart": "14:00",
  "newTimeWindowEnd": "17:00",
  "reason": "Warehouse loading dock maintenance"
}

```

* **Responses:**

  * `200 OK`: Updated pickup object; logs `ReschedulePickupCommand` in audit history.

### 4.3 Cancel Pickup

* **Method & Path:** `PATCH /api/v1/pickups/{pickupId}/cancel`

* **Access:** `DISPATCHER`, `MERCHANT`, `ADMIN`

* **Path Parameters:**

  * `pickupId` (`Long`)

* **Request Body:**

```
{
  "reason": "Order batch delayed"
}

```

* **Responses:**

  * `200 OK`: Pickup status updated to `CANCELLED` and associated shipments released.

### 4.4 Get Pickup Command / Audit History

* **Method & Path:** `GET /api/v1/pickups/{pickupId}/audit-log`

* **Access:** `DISPATCHER`, `ADMIN`

* **Path Parameters:**

  * `pickupId` (`Long`)

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": [
        {
          "commandId": 1,
          "action": "SCHEDULE_PICKUP",
          "executedBy": "dispatcher@platform.com",
          "executedAt": "2026-12-04T18:20:00Z",
          "details": "Scheduled for 2026-12-05 09:00-13:00"
        },
        {
          "commandId": 2,
          "action": "RESCHEDULE_PICKUP",
          "executedBy": "dispatcher@platform.com",
          "executedAt": "2026-12-04T18:25:00Z",
          "details": "Moved to 2026-12-06 14:00-17:00"
        }
      ]
    }
    
    ```

## 5. Tracking & Customer Notifications

> **Design Patterns:** **State** pattern for enforcing valid shipment lifecycle transitions; **Observer** pattern for publishing status updates and delivery exceptions to subscribers.

### 5.1 Import / Simulate Single Tracking Event

* **Method & Path:** `POST /api/v1/tracking/{trackingNumber}/events`

* **Access:** `DISPATCHER`, `ADMIN`

* **Path Parameters:**

  * `trackingNumber` (`String`, e.g., `TRK-DHL-884120`)

* **Request Body:**

```
{
  "eventType": "EXCEPTION",
  "subStatus": "ADDRESS_INCOMPLETE",
  "location": "Cairo Sorting Hub",
  "description": "Recipient apartment number missing",
  "eventTimestamp": "2026-12-05T14:30:00Z"
}

```

* **Responses:**

  * `201 Created`: Transitions shipment state (validated via State pattern) and triggers Observer notifications.

  * `409 Conflict`: Illegal state transition (e.g., moving from `DELIVERED` back to `IN_TRANSIT`).

### 5.2 Bulk Import Simulated Tracking Events

* **Method & Path:** `POST /api/v1/tracking/events/import`

* **Access:** `DISPATCHER`, `ADMIN`

* **Request Body:**

```
{
  "events": [
    {
      "trackingNumber": "TRK-DHL-884120",
      "eventType": "IN_TRANSIT",
      "location": "Alexandria Hub",
      "description": "Departed facility",
      "eventTimestamp": "2026-12-05T10:00:00Z"
    },
    {
      "trackingNumber": "TRK-DHL-884121",
      "eventType": "DELIVERED",
      "location": "Giza",
      "description": "Signed by recipient",
      "eventTimestamp": "2026-12-05T11:15:00Z"
    }
  ]
}

```

* **Responses:**

  * `200 OK`: Summary report of imported vs. rejected events.

### 5.3 Get Shipment Tracking Timeline

* **Method & Path:** `GET /api/v1/tracking/{trackingNumber}`

* **Access:** Public / Authenticated

* **Path Parameters:**

  * `trackingNumber` (`String`)

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": {
        "trackingNumber": "TRK-DHL-884120",
        "currentState": "EXCEPTION",
        "hasException": true,
        "timeline": [
          {
            "eventType": "LABEL_CREATED",
            "location": "Cairo",
            "description": "Shipment information sent to carrier",
            "timestamp": "2026-12-04T18:15:00Z"
          },
          {
            "eventType": "EXCEPTION",
            "location": "Cairo Sorting Hub",
            "description": "Recipient apartment number missing",
            "timestamp": "2026-12-05T14:30:00Z"
          }
        ]
      }
    }
    
    ```

### 5.4 Get User Notifications Feed

* **Method & Path:** `GET /api/v1/notifications`

* **Access:** Authenticated

* **Query Parameters:**

  * `unreadOnly` (`boolean`, default `false`)

* **Responses:**

  * `200 OK`: List of triggered customer updates and delivery exception alerts.

## 6. Returns, Claims & Reports

> **Design Patterns:** **Chain of Responsibility** for return/claim eligibility verification; **Template Method** for standardized cost and performance reporting.

### 6.1 Request a Return (RMA)

* **Method & Path:** `POST /api/v1/returns`

* **Access:** `CUSTOMER`, `MERCHANT`

* **Request Body:**

```
{
  "originalShipmentId": 5001,
  "reason": "WRONG_ITEM_SENT",
  "comments": "Received US layout instead of UK layout",
  "itemIds": [1]
}

```

* **Responses:**

  * `201 Created`:

    ```
    {
      "success": true,
      "statusCode": 201,
      "data": {
        "returnId": 901,
        "rmaNumber": "RMA-2026-901",
        "status": "APPROVED",
        "returnTrackingNumber": "TRK-RET-77102",
        "eligibilityChecksPassed": [
          "DELIVERED_STATUS_CHECK",
          "RETURN_WINDOW_14_DAYS",
          "NON_HAZMAT_CHECK"
        ]
      }
    }
    
    ```

  * `422 Unprocessable Entity`: Rejected by eligibility chain (e.g., `"Return window of 14 days has expired"`).

### 6.2 Submit a Delivery Claim (Damaged / Lost / Late)

* **Method & Path:** `POST /api/v1/claims`

* **Access:** `MERCHANT`, `CUSTOMER`

* **Request Body:**

```
{
  "shipmentId": 5001,
  "claimType": "DAMAGED",
  "claimedAmount": 120.00,
  "description": "Outer box crushed, keyboard PCB snapped"
}

```

* **Responses:**

  * `201 Created`:

    ```
    {
      "success": true,
      "statusCode": 201,
      "data": {
        "claimId": 401,
        "status": "UNDER_REVIEW",
        "insuredCoverage": true,
        "maxPayoutEligible": 120.00
      }
    }
    
    ```

### 6.3 Resolve / Process Claim

* **Method & Path:** `PATCH /api/v1/claims/{claimId}/resolve`

* **Access:** `ADMIN`

* **Path Parameters:**

  * `claimId` (`Long`)

* **Request Body:**

```
{
  "resolution": "APPROVED",
  "approvedPayoutAmount": 120.00,
  "adminNotes": "Verified carrier damage report and active insurance add-on"
}

```

* **Responses:**

  * `200 OK`: Claim resolved and payout recorded.

### 6.4 Generate Shipping Cost & Carrier Performance Report

* **Method & Path:** `GET /api/v1/reports/performance`

* **Access:** `MERCHANT`, `ADMIN`

* **Query Parameters:**

  * `fromDate` (`ISO Date`, e.g., `2026-11-01`)

  * `toDate` (`ISO Date`, e.g., `2026-12-04`)

  * `carrierCode` (optional): Filter by specific carrier

* **Responses:**

  * `200 OK`:

    ```
    {
      "success": true,
      "statusCode": 200,
      "data": {
        "period": { "from": "2026-11-01", "to": "2026-12-04" },
        "totalShipments": 142,
        "totalShippingSpend": 3840.50,
        "averageCostPerShipment": 27.05,
        "onTimeDeliveryRatePercent": 91.5,
        "exceptionRatePercent": 4.2,
        "returnRatePercent": 6.3,
        "carrierBreakdown": [
          {
            "carrierCode": "DHL_SIM",
            "shipmentsCount": 90,
            "totalSpend": 2700.00,
            "onTimeRatePercent": 94.4,
            "claimsCount": 1
          },
          {
            "carrierCode": "ARAMEX_SIM",
            "shipmentsCount": 52,
            "totalSpend": 1140.50,
            "onTimeRatePercent": 86.5,
            "claimsCount": 3
          }
        ]
      }
    }
    
    ```

## GoF Design Pattern Architecture Summary

| Category | Pattern | Participating Classes | Endpoints Powered | 
| ----- | ----- | ----- | ----- | 
| **Creational** | **Factory Method / Abstract Factory** | `CarrierAdapterFactory`, `DhlAdapter`, `AramexAdapter` | `/carriers`, `/quotes/compare`, `/shipments/{id}/label`, `/tracking` | 
| **Creational** | **Builder** | `ShipmentBuilder`, `ShipmentDirector` | `POST /shipments`, `POST /shipments/consolidate` | 
| **Structural** | **Composite** | `ShipmentComponent`, `SingleParcel`, `ConsolidatedShipment` | `POST /shipments/consolidate`, `GET /shipments/{id}` | 
| **Structural** | **Decorator** | `RateCalculator`, `InsuranceDecorator`, `FragileDecorator`, `SignatureDecorator` | `POST /quotes/compare` | 
| **Behavioral** | **Strategy** | `PricingStrategy`, `WeightPricingStrategy`, `ZoneDistanceStrategy` | `POST /quotes/compare` | 
| **Behavioral** | **Command** | `DispatchCommand`, `SchedulePickupCommand`, `ReschedulePickupCommand`, `CancelPickupCommand` | `/pickups/**`, `/pickups/{id}/undo` | 
| **Behavioral** | **State** | `ShipmentState`, `CreatedState`, `InTransitState`, `ExceptionState`, `DeliveredState` | `POST /tracking/{trackingNumber}/events` | 
| **Behavioral** | **Chain of Responsibility** | `EligibilityHandler`, `DeliveredStatusHandler`, `ReturnWindowHandler`, `InsuranceHandler` | `POST /returns`, `POST /claims` | 
| **Behavioral** | **Observer** | `TrackingEventPublisher`, `EmailNotificationObserver`, `InAppNotificationObserver` | `POST /tracking/**`, `/notifications/**` | 
