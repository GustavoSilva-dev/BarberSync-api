package com.barbersync.barbersync_api.security;

import com.barbersync.barbersync_api.model.Usuario;
import com.barbersync.barbersync_api.model.enums.BsRole;
import com.barbersync.barbersync_api.model.enums.Roles;
import lombok.Getter;
import org.jspecify.annotations.Nullable;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

@Getter
public class UsuarioAutenticado implements UserDetails {

    private final Usuario usuario;
    private final BsRole bsRole;
    private final UUID barbeariaId;
    private final Roles roleNaBarbearia;

    public UsuarioAutenticado(Usuario usuario, BsRole bsRole, UUID barbeariaId, Roles roleNaBarbearia) {
        this.usuario = usuario;
        this.bsRole = bsRole != null ? bsRole : BsRole.USER;
        this.barbeariaId = barbeariaId;
        this.roleNaBarbearia = roleNaBarbearia;
    }

    public Long getUsuarioId() {
        return usuario.getId();
    }

    public boolean isBsAdmin() {
        return bsRole == BsRole.ADMIN;
    }

    public boolean isAdminNaBarbearia() {
        return roleNaBarbearia == Roles.ADMIN;
    }

    public boolean isBarbeiroNaBarbearia() {
        return roleNaBarbearia == Roles.BARBEIRO;
    }

    public boolean isClienteNaBarbearia() {
        return roleNaBarbearia == Roles.CLIENTE;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        List<GrantedAuthority> authorities = new ArrayList<>();
        authorities.add(new SimpleGrantedAuthority("BS_" + bsRole.name()));
        if (roleNaBarbearia != null) {
            authorities.add(new SimpleGrantedAuthority(roleNaBarbearia.name()));
        }
        return authorities;
    }

    @Override
    public @Nullable String getPassword() {
        return usuario.getSenha();
    }

    @Override
    public String getUsername() {
        return usuario.getEmail();
    }
}
