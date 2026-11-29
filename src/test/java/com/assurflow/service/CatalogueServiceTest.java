package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.model.Garantie;
import com.assurflow.model.TypeAssurance;
import com.assurflow.repository.ContratRepository;
import com.assurflow.repository.GarantieRepository;
import com.assurflow.repository.TypeAssuranceRepository;
import com.assurflow.web.form.GarantieForm;
import com.assurflow.web.form.TypeAssuranceForm;
import java.math.BigDecimal;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class CatalogueServiceTest {

    private TypeAssuranceRepository types;
    private GarantieRepository garanties;
    private CatalogueService service;

    @BeforeEach
    void preparer() {
        types = mock(TypeAssuranceRepository.class);
        garanties = mock(GarantieRepository.class);
        when(types.save(any())).thenAnswer(i -> i.getArgument(0));
        when(garanties.save(any())).thenAnswer(i -> i.getArgument(0));
        service = new CatalogueService(types, garanties, mock(ContratRepository.class));
    }

    private Garantie garantie(long id, boolean actif) {
        Garantie g = new Garantie();
        g.setId(id);
        g.setNom("Vol");
        g.setActif(actif);
        when(garanties.findById(id)).thenReturn(Optional.of(g));
        return g;
    }

    @Test
    void garantieUtiliseeDesactiveeEtNonSupprimee() {
        Garantie g = garantie(3L, true);
        when(garanties.isUtilisee(3L)).thenReturn(true);

        assertThat(service.supprimerOuDesactiverGarantie(3L)).isEqualTo(CatalogueService.Suppression.DESACTIVEE);
        assertThat(g.isActif()).isFalse();
        verify(garanties, never()).delete(any());
        verify(garanties, never()).retirerDesTypes(any());
    }

    @Test
    void garantieInutiliseeRetireeDesTypesPuisSupprimee() {
        Garantie g = garantie(4L, true);

        assertThat(service.supprimerOuDesactiverGarantie(4L)).isEqualTo(CatalogueService.Suppression.SUPPRIMEE);
        verify(garanties).retirerDesTypes(4L);
        verify(garanties).delete(g);
    }

    @Test
    void codeGenereDepuisLeNom() {
        assertThat(CatalogueService.codeDepuisNom("Assurance animaux")).isEqualTo("ASSURANCE_ANIMAUX");
        assertThat(CatalogueService.codeDepuisNom("  Dégât des eaux ! ")).isEqualTo("DEGAT_DES_EAUX");
        assertThat(CatalogueService.codeDepuisNom("Responsabilité civile vie privée étendue"))
                .hasSizeLessThanOrEqualTo(30).isEqualTo("RESPONSABILITE_CIVILE_VIE_PRIV");
        assertThat(CatalogueService.codeDepuisNom("A")).isEqualTo("CODE_A");
    }

    @Test
    void codeGenereRenduUnique() {
        Set<String> existants = Set.of("ASSURANCE_ANIMAUX", "ASSURANCE_ANIMAUX_2");
        assertThat(CatalogueService.codeAttribue("", "Assurance animaux", existants::contains))
                .isEqualTo("ASSURANCE_ANIMAUX_3");
    }

    @Test
    void codeSaisiDejaPrisRefuse() {
        assertThatThrownBy(() -> CatalogueService.codeAttribue("AUTO", "Auto", Set.of("AUTO")::contains))
                .isInstanceOf(RegleMetierException.class).hasMessage("Ce code existe déjà.");
    }

    @Test
    void creationDUnTypeAvecSesGarantiesEtUnCodeGenere() {
        garantie(1L, true);
        garantie(2L, true);
        TypeAssuranceForm f = new TypeAssuranceForm();
        f.setNom("Assurance animaux");
        f.setDescription("Chiens et chats");
        f.setPrixBase("120,5");
        f.setGarantieIds(Set.of(1L, 2L));

        TypeAssurance t = service.creerType(f);

        assertThat(t.getCode()).isEqualTo("ASSURANCE_ANIMAUX");
        assertThat(t.getPrixBase()).isEqualByComparingTo(new BigDecimal("120.50"));
        assertThat(t.getGarantiesDisponibles()).hasSize(2);
        assertThat(t.isActif()).isTrue();
    }

    @Test
    void uneGarantieInactiveNePeutPasEtreProposee() {
        garantie(9L, false);
        TypeAssuranceForm f = new TypeAssuranceForm();
        f.setNom("Test");
        f.setPrixBase("10");
        f.setGarantieIds(Set.of(9L));

        assertThatThrownBy(() -> service.creerType(f)).hasMessage("Choisissez uniquement des garanties actives.");
    }

    @Test
    void garantieCreeeAvecSesMontants() {
        GarantieForm f = new GarantieForm();
        f.setCode("MORSURE");
        f.setNom("Morsure");
        f.setPlafond("2000");
        f.setFranchise("50,00");
        f.setTarifAnnuel("15.5");

        Garantie g = service.creerGarantie(f);

        assertThat(g.getCode()).isEqualTo("MORSURE");
        assertThat(g.getFranchise()).isEqualByComparingTo("50");
        assertThat(g.getTarifAnnuel()).isEqualByComparingTo("15.50");
    }
}
