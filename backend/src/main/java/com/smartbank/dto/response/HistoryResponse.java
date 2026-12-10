package com.smartbank.dto.response;
import java.util.List;
public record HistoryResponse(List<TransactionResponse> content,int page,int size,long totalElements,int totalPages) {}
