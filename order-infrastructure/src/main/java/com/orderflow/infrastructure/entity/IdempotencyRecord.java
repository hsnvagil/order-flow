package com.orderflow.infrastructure.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.OffsetDateTime;

@Entity
@Table(name = "idempotency_records")
public class IdempotencyRecord {

    @Id
    @Column(name = "idempotency_key", nullable = false, length = 100)
    private String idempotencyKey;

    @Column(name = "status", nullable = false)
    private int statusCode;

    @Column(name ="response_body", columnDefinition = "text")
    private String responseBody;

    @Column(name = "created_at", nullable = false)
    private OffsetDateTime createdAt;

    public IdempotencyRecord(){

    }

    public IdempotencyRecord(String idempotencyKey, int statusCode, String responseBody, OffsetDateTime createdAt){
        this.idempotencyKey = idempotencyKey;
        this.statusCode = statusCode;
        this.responseBody = responseBody;
        this.createdAt = createdAt;
    }

    public String getIdempotencyKey() {return idempotencyKey;}

    public int getStatusCode() {return statusCode;}

    public String getResponseBody() {return responseBody;}

    public OffsetDateTime getCreatedAt() {return createdAt;}

}
