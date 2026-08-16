package com.example.finventory.web.dto;

import java.util.List;

/**
 * ImportResultDto
 *
 * <p>Response for a CSV import - deliberately reports partial success:
 * a malformed row does not abort the whole import, it's recorded in
 * {@code errors} (1-indexed row number, message) while every valid row
 * still gets imported. The caller decides whether that's acceptable or
 * whether to fix the file and re-import.</p>
 */
public record ImportResultDto(int totalRows, int successCount, List<String> errors) {
}
