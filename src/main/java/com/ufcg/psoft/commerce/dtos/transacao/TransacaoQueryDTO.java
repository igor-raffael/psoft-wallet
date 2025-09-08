package com.ufcg.psoft.commerce.dtos.transacao;

import com.ufcg.psoft.commerce.enums.TipoAtivo;
import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class TransacaoQueryDTO {

    private Long clienteId;

    private TipoAtivo tipoAtivo;

    private LocalDate data;

    private String tipoOperacao;

    @NotBlank(message = "Código de acesso é obrigatório")
    private String codigoAcesso;


}
