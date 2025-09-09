package com.ufcg.psoft.commerce.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

@ResponseStatus(HttpStatus.CONFLICT)
public class ResgateNaoConfirmadoException extends RuntimeException {
    public ResgateNaoConfirmadoException() {
        super("Resgate nao foi julgado pelo administrador!");
    }
}
