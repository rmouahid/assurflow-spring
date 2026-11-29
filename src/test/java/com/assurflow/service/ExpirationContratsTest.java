package com.assurflow.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.assurflow.config.PlanificationConfig;
import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.scheduling.annotation.Scheduled;

class ExpirationContratsTest {

    private final ApplicationContextRunner contexte = new ApplicationContextRunner()
            .withUserConfiguration(PlanificationConfig.class, ExpirationContrats.class)
            .withBean(ContratService.class, () -> mock(ContratService.class));

    @Test
    void active_par_defaut() {
        contexte.run(ctx -> assertThat(ctx).hasSingleBean(ExpirationContrats.class));
    }

    @Test
    void desactivee_par_la_propriete_sans_aucun_appel() {
        contexte.withPropertyValues("assurflow.planification.active=false").run(ctx -> {
            assertThat(ctx).doesNotHaveBean(ExpirationContrats.class);
            verify(ctx.getBean(ContratService.class), never()).expirerContratsEchus();
        });
    }

    @Test
    void expire_et_renvoie_le_nombre() {
        ContratService service = mock(ContratService.class);
        when(service.expirerContratsEchus()).thenReturn(3);
        assertThat(new ExpirationContrats(service).expirer()).isEqualTo(3);
    }

    @Test
    void une_erreur_ne_remonte_pas() {
        ContratService service = mock(ContratService.class);
        when(service.expirerContratsEchus()).thenThrow(new IllegalStateException("base indisponible"));
        assertThat(new ExpirationContrats(service).expirer()).isEqualTo(-1);
    }

    @Test
    void planifiee_chaque_nuit_a_2h() throws NoSuchMethodException {
        Method m = ExpirationContrats.class.getMethod("chaqueNuit");
        assertThat(m.getAnnotation(Scheduled.class).cron()).isEqualTo("0 0 2 * * *");
    }
}
