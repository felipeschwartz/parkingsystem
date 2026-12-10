package com.github.felipeschwartz.parkingsystem.controller.docs;

import org.springframework.web.bind.annotation.RequestParam;
import com.github.felipeschwartz.parkingsystem.model.dto.PagedResponse;

import org.springframework.hateoas.EntityModel;
import com.github.felipeschwartz.parkingsystem.model.dto.SubscriptionContractDTO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.parameters.RequestBody;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;



public interface SubscriptionContractControllerDocs {
    @Operation(
            summary = "Finds all subscription contracts",
            description = "Finds all subscription contracts on database.",
            tags = {"Subscription Contract"},
            responses = {
                    @ApiResponse(
                            description = "Success",
                            responseCode = "200",
                            content = {
                                    @Content(
                                            mediaType = MediaType.APPLICATION_JSON_VALUE,
                                            schema = @Schema(implementation = PagedResponse.class))}),
                    @ApiResponse(description = "No Content", responseCode = "204", content = @Content),
                    @ApiResponse(description = "Bad Request", responseCode = "400", content = @Content),
                    @ApiResponse(description = "Unauthorized", responseCode = "401", content = @Content),
                    @ApiResponse(description = "Not found", responseCode = "404", content = @Content),
                    @ApiResponse(description = "Internal Server Error", responseCode = "500", content = @Content)
            }
    )
    PagedResponse<EntityModel<SubscriptionContractDTO>> findAll(@RequestParam(name = "page", defaultValue = "0") Integer page,
            @RequestParam(name = "pageSize", defaultValue = "10") Integer pageSize);

    @Operation(
            summary = "Finds a subscription contract",
            description = "Finds a subscription contract by their Id.",
            tags = {"Subscription Contract"},
            responses = {
                    @ApiResponse(
                            description = "Success",
                            responseCode = "200",
                            content = @Content(schema = @Schema(implementation = SubscriptionContractDTO.class))
                    ),
                    @ApiResponse(description = "No Content", responseCode = "204", content = @Content),
                    @ApiResponse(description = "Bad Request", responseCode = "400", content = @Content),
                    @ApiResponse(description = "Unauthorized", responseCode = "401", content = @Content),
                    @ApiResponse(description = "Not found", responseCode = "404", content = @Content),
                    @ApiResponse(description = "Internal Server Error", responseCode = "500", content = @Content)
            }
    )
    EntityModel<SubscriptionContractDTO> findById(@PathVariable Long id);

    
    
    @Operation(
            summary = "Creates a new subscription contract",
            description = "Creates a new subscription contract with the provided details. The contract starts as PENDING_PAYMENT and a payment is generated from the plan rate (endDate is required to price it); it becomes ACTIVE when that payment is paid. Find the payment with GET /api/payment/v1/contract/{contractId}.",
            tags = {"Subscription Contract"},
            requestBody = @RequestBody(
                    description = "SubscriptionContract details for creation",
                    required = true,
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubscriptionContractDTO.class))
            ),
            responses = {
                    @ApiResponse(
                            description = "Success",
                            responseCode = "200",
                            content = @Content(schema = @Schema(implementation = SubscriptionContractDTO.class))
                    ),
                    @ApiResponse(description = "No Content", responseCode = "204", content = @Content),
                    @ApiResponse(description = "Bad Request", responseCode = "400", content = @Content),
                    @ApiResponse(description = "Unauthorized", responseCode = "401", content = @Content),
                    @ApiResponse(description = "Not found", responseCode = "404", content = @Content),
                    @ApiResponse(description = "Internal Server Error", responseCode = "500", content = @Content)
            }
    )
    ResponseEntity<EntityModel<SubscriptionContractDTO>> create(@RequestBody @Valid SubscriptionContractDTO subscriptionContractDTO);



    @Operation(
            summary = "Updates an existing subscription contract",
            description = "Updates an existing subscription contract identified by their ID.",
            tags = {"Subscription Contract"},
            requestBody = @RequestBody(
                    description = "Updated subscription contract details",
                    required = true,
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubscriptionContractDTO.class))
            ),
            responses = {
                    @ApiResponse(
                            description = "Success",
                            responseCode = "200",
                            content = @Content(schema = @Schema(implementation = SubscriptionContractDTO.class))
                    ),
                    @ApiResponse(description = "No Content", responseCode = "204", content = @Content),
                    @ApiResponse(description = "Bad Request", responseCode = "400", content = @Content),
                    @ApiResponse(description = "Unauthorized", responseCode = "401", content = @Content),
                    @ApiResponse(description = "Not found", responseCode = "404", content = @Content),
                    @ApiResponse(description = "Internal Server Error", responseCode = "500", content = @Content)
            }
    )
    ResponseEntity<EntityModel<SubscriptionContractDTO>> update(@RequestBody @Valid SubscriptionContractDTO subscriptionContractDTO);



    @Operation(
            summary = "Renew an existing subscription contract",
            description = "Renew an existing subscription contract identified by their ID. A renewal payment is generated for the extra period; the new endDate only takes effect once it is paid. Only one renewal payment can be pending at a time.",
            tags = {"Subscription Contract"},
            requestBody = @RequestBody(
                    description = "Updated subscription contract details",
                    required = true,
                    content = @Content(mediaType = "application/json", schema = @Schema(implementation = SubscriptionContractDTO.class))
            ),
            responses = {
                    @ApiResponse(
                            description = "Success",
                            responseCode = "200",
                            content = @Content(schema = @Schema(implementation = SubscriptionContractDTO.class))
                    ),
                    @ApiResponse(description = "No Content", responseCode = "204", content = @Content),
                    @ApiResponse(description = "Bad Request", responseCode = "400", content = @Content),
                    @ApiResponse(description = "Unauthorized", responseCode = "401", content = @Content),
                    @ApiResponse(description = "Not found", responseCode = "404", content = @Content),
                    @ApiResponse(description = "Internal Server Error", responseCode = "500", content = @Content)
            }
    )
    ResponseEntity<EntityModel<SubscriptionContractDTO>> renew(@PathVariable Long id, @RequestBody SubscriptionContractDTO subscriptionContractDTO);



    @Operation(
            summary = "Deletes a subscription contract",
            description = "Deletes a subscription contract identified by their ID.",
            tags = {"Subscription Contract"},
            responses = {
                    @ApiResponse(
                            description = "No Content",
                            responseCode = "204",
                            content = @Content),
                    @ApiResponse(description = "Bad Request", responseCode = "400", content = @Content),
                    @ApiResponse(description = "Unauthorized", responseCode = "401", content = @Content),
                    @ApiResponse(description = "Not found", responseCode = "404", content = @Content),
                    @ApiResponse(description = "Internal Server Error", responseCode = "500", content = @Content)
            }
    )
    ResponseEntity<?> delete(@PathVariable Long id);
}
