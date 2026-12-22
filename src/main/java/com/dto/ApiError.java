package com.dto;

import java.util.List;

public record ApiError(String status, String message, List<String> subErrors) {
}
