package com.example.finventory.domain;

/**
 * Role
 *
 * <p><b>Responsibility:</b> the three access levels in this system.</p>
 * <ul>
 *   <li>{@code STAFF} - operational access: record stock movements and
 *       transactions, view analytics; cannot manage users or delete
 *       inventory items.</li>
 *   <li>{@code ADMIN} - full operational access: manage inventory items,
 *       record/reverse transactions, view all analytics, import
 *       inventory/transaction CSVs. Cannot manage user accounts.</li>
 *   <li>{@code SUPER_ADMIN} - everything ADMIN can do, plus user
 *       management (create accounts, assign roles, enable/disable
 *       logins). The only role that can create other SUPER_ADMIN
 *       accounts.</li>
 * </ul>
 */
public enum Role {
    STAFF,
    ADMIN,
    SUPER_ADMIN
}
