package br.com.safeyou.backend.dto;

public record LoginDTO(String login, String password, String code2FA) {}