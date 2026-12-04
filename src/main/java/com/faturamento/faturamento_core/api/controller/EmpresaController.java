package com.faturamento.faturamento_core.api.controller;

import com.faturamento.faturamento_core.domain.dto.empresa.EmpresaRequestDTO;
import com.faturamento.faturamento_core.domain.dto.empresa.EmpresaResponseDTO;
import com.faturamento.faturamento_core.domain.service.EmpresaService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.util.UriComponentsBuilder;

@RestController
@RequestMapping("/empresas")
@SecurityRequirement(name = "bearerAuth")
public class EmpresaController {

    private final EmpresaService empresaService;

    public EmpresaController(EmpresaService empresaService) {
        this.empresaService = empresaService;
    }

    @GetMapping
    public ResponseEntity<Page<EmpresaResponseDTO>> listarTodas(
            @PageableDefault(size = 20, page = 0, sort = "razaoSocial") Pageable pageable) {
        Page<EmpresaResponseDTO> empresas = empresaService.listarTodos(pageable);

        return ResponseEntity.ok().body(empresas);
    }

    @GetMapping("/{id}")
    public ResponseEntity<EmpresaResponseDTO> buscarPorId(@PathVariable long id) {
        EmpresaResponseDTO empresa = empresaService.buscarPorId(id);

        return ResponseEntity.ok().body(empresa);
    }

    @PostMapping
    public ResponseEntity<EmpresaResponseDTO> cadastrar(@RequestBody @Valid EmpresaRequestDTO request, UriComponentsBuilder uriBuilder) {
        EmpresaResponseDTO empresa = empresaService.salvarEmpresa(request);
        var uri = uriBuilder.path("/empresas/{id}").buildAndExpand(empresa.id()).toUri();

        return ResponseEntity.created(uri).body(empresa);
    }

    @PutMapping("/{id}")
    public ResponseEntity<EmpresaResponseDTO> atualizar(@PathVariable long id, @RequestBody @Valid EmpresaRequestDTO request) {
        EmpresaResponseDTO empresaAtualizada = empresaService.atualizarEmpresa(id, request);

        return ResponseEntity.status(HttpStatus.OK).body(empresaAtualizada);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> excluir(@PathVariable long id) {
        empresaService.inativarEmpresa(id);

        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/{id}/reativar")
    public ResponseEntity<EmpresaResponseDTO> reativar(@PathVariable Long id) {
        EmpresaResponseDTO empresa = empresaService.reativarEmpresa(id);

        return ResponseEntity.ok(empresa);
    }
}
