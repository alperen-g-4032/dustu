package com.dustu.role.service;

import com.dustu.role.entity.Role;
import com.dustu.role.entity.RoleName;
import com.dustu.role.repository.RoleRepository;
import org.springframework.stereotype.Service;

@Service
public class RoleService {

    private final RoleRepository roles;

    public RoleService(RoleRepository roles) {
        this.roles = roles;
    }

    public Role get(RoleName name) {
        return roles.findByName(name).orElseThrow(() -> new IllegalStateException("Rol yok: " + name));
    }
}
