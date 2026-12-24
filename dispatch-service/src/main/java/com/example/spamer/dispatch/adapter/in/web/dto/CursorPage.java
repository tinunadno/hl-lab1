package com.example.spamer.dispatch.adapter.in.web.dto;

import java.util.List;


public record CursorPage<T>(List<T> items, String nextCursor) {
}
