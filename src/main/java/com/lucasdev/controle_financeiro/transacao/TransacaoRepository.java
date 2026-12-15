package com.lucasdev.controle_financeiro.transacao;

import com.lucasdev.controle_financeiro.categoria.GrupoCategoria;
import com.lucasdev.controle_financeiro.relatorio.TotalPorCategoria;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public interface TransacaoRepository extends JpaRepository<Transacao, Long>,
                                            JpaSpecificationExecutor<Transacao> {
    boolean existsByCategoriaId(Long categoriaId);
    List<Transacao> id(Long id);

    @Query("""
        SELECT COALESCE(SUM(t.valor), 0)
        FROM Transacao t
        WHERE t.usuario.id = :usuarioId
          AND t.tipo = :tipo
          AND t.data BETWEEN :inicio AND :fim
        """)
    BigDecimal somarPorTipoEPeriodo(@Param("usuarioId") Long usuarioId,
                                    @Param("tipo") TipoTransacao tipo,
                                    @Param("inicio") LocalDate inicio,
                                    @Param("fim") LocalDate fim);

    @Query("""
        SELECT new com.lucasdev.controle_financeiro.relatorio.TotalPorCategoria(c.nome, SUM(t.valor))
        FROM Transacao t
        JOIN t.categoria c
        WHERE t.usuario.id = :usuarioId
          AND t.tipo = :tipo
          AND t.data BETWEEN :inicio AND :fim
        GROUP BY c.nome
        ORDER BY SUM(t.valor) DESC
        """)
    List<TotalPorCategoria> somarPorCategoria(@Param("usuarioId") Long usuarioId,
                                              @Param("tipo") TipoTransacao tipo,
                                              @Param("inicio") LocalDate inicio,
                                              @Param("fim") LocalDate fim);

    @Query("""
        SELECT COALESCE(SUM(t.valor), 0)
        FROM Transacao t
        JOIN t.categoria c
        WHERE t.usuario.id = :usuarioId
          AND t.tipo = :tipo
          AND c.grupo = :grupo
          AND t.data BETWEEN :inicio AND :fim
        """)
    BigDecimal somarPorGrupoEPeriodo(@Param("usuarioId") Long usuarioId,
                                     @Param("tipo") TipoTransacao tipo,
                                     @Param("grupo") GrupoCategoria grupo,
                                     @Param("inicio") LocalDate inicio,
                                     @Param("fim") LocalDate fim);

    Optional<Transacao> findByIdAndUsuarioId(Long id, Long usuarioId);

    void deleteByUsuarioId(Long usuarioId);
}
