package com.ejemplo.msadoptante.service.impl;

import com.ejemplo.msadoptante.entity.Adoptante;
import com.ejemplo.msadoptante.repository.AdoptanteRepository;
import com.ejemplo.msadoptante.service.AdoptanteService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class AdoptanteServiceImpl implements AdoptanteService {

    private final AdoptanteRepository adoptanteRepository;

    @Override
    public List<Adoptante> listar() {
        return adoptanteRepository.findAll();
    }

    @Override
    public Optional<Adoptante> buscarPorId(Integer id) {
        return adoptanteRepository.findById(id);
    }

    @Override
    public boolean existeDni(String dni) {
        return adoptanteRepository.existsByDni(dni);
    }

    @Override
    public Adoptante guardar(Adoptante adoptante) {
        adoptante.setId(null);   // siempre crea uno nuevo, aunque Swagger envíe "id": 0
        return adoptanteRepository.save(adoptante);
    }

    @Override
    public Optional<Adoptante> actualizar(Integer id, Adoptante adoptante) {
        return adoptanteRepository.findById(id).map(actual -> {
            adoptante.setId(id);
            return adoptanteRepository.save(adoptante);
        });
    }

    @Override
    public void eliminar(Integer id) {
        adoptanteRepository.deleteById(id);
    }
}
