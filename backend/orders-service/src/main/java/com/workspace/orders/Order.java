package com.workspace.orders;

import java.time.OffsetDateTime;
import java.util.UUID;

public record Order(UUID id, String customer, String description, int quantity, OffsetDateTime createdAt) {}