package com.taxscanner.api.dto.auth;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

/**
 * See API contract §2.2 for the important note on what the top-level
 * `role` field does and doesn't control — it is NOT simply "role on the
 * first account." It's "admin" for platform admins, else "owner" if the
 * user owns >=1 account, else "manager". Per-account permissions come
 * from AccountDto.role inside `accounts`, never from this field.
 */
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {
    private String name;
    private String phone;
    private String role;
    private List<AccountDto> accounts;
}
