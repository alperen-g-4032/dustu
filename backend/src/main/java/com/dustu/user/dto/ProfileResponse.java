package com.dustu.user.dto;

import java.util.List;

public record ProfileResponse(long id, String fullName, String email, List<String> roles, List<String> permissions) {
}
