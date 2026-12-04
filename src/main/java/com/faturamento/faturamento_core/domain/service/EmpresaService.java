package com.faturamento.faturamento_core.domain.service;

import com.faturamento.faturamento_core.domain.dto.empresa.EmpresaRequestDTO;
import com.faturamento.faturamento_core.domain.dto.empresa.EmpresaResponseDTO;
import com.faturamento.faturamento_core.domain.exception.CnpjDuplicadoException;
import com.faturamento.faturamento_core.domain.exception.EmpresaNaoEncontradaException;
import com.faturamento.faturamento_core.domain.model.Empresa;
import com.faturamento.faturamento_core.domain.repository.EmpresaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EmpresaService {

    private final EmpresaRepository empresaRepository;

    public EmpresaService(EmpresaRepository empresaRepository) {
        this.empresaRepository = empresaRepository;
    }

    @Transactional(readOnly = true)
    public Page<EmpresaResponseDTO> listarTodos(Pageable pageable) {
        return empresaRepository.findAllByAtivoTrue(pageable)
                .map(EmpresaResponseDTO::fromEntity);
    }

    @Transactional(readOnly = true)
    public EmpresaResponseDTO buscarPorId(long id) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new EmpresaNaoEncontradaException("Não existe uma empresa cadastrada com o Id: " + id));
        return EmpresaResponseDTO.fromEntity(empresa);

    }

    @Transactional
    public EmpresaResponseDTO salvarEmpresa(EmpresaRequestDTO request) {
        if (empresaRepository.existsByCnpj(request.cnpj())) {
            throw new CnpjDuplicadoException("Já existe uma empresa cadastrada com este CNPJ.");
        }
        Empresa novaEmpresa = request.toEntity();

        Empresa empresaSalva = empresaRepository.save(novaEmpresa);
        return EmpresaResponseDTO.fromEntity(empresaSalva);
    }
    @Transactional
    public EmpresaResponseDTO atualizarEmpresa(Long id, EmpresaRequestDTO request) {
        Empresa empresaExistente = empresaRepository.findById(id)
                .orElseThrow(() -> new EmpresaNaoEncontradaException("Não existe uma empresa cadastrada com o Id: " + id));
        if (!empresaExistente.getCnpj().equals(request.cnpj())) {
            if (empresaRepository.existsByCnpj(request.cnpj())) {
                throw new CnpjDuplicadoException("Ja existe outra empresa cadastrada com esse CNPJ");
            }
        }
        empresaExistente.setRazaoSocial(request.razaoSocial());
        empresaExistente.setCnpj(request.cnpj());
        empresaExistente.setInscricaoEstadual(request.inscricaoEstadual());

        Empresa empresaSalva = empresaRepository.save(empresaExistente);

        return EmpresaResponseDTO.fromEntity(empresaSalva);
    }

    @Transactional
    public void inativarEmpresa(Long id) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new EmpresaNaoEncontradaException("Empresa não encontrada com o Id: " + id));

        empresa.setAtivo(false);
        empresaRepository.save(empresa);
    }

    @Transactional
    public EmpresaResponseDTO reativarEmpresa(Long id) {
        Empresa empresa = empresaRepository.findById(id)
                .orElseThrow(() -> new EmpresaNaoEncontradaException("Empresa não encontrada com o Id: " + id));

        empresa.setAtivo(true);
        empresaRepository.save(empresa);

        return EmpresaResponseDTO.fromEntity(empresa);
    }
}