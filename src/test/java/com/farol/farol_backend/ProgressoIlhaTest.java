package com.farol.farol_backend;

import com.farol.farol_backend.service.ProgressoIlha;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ProgressoIlhaTest {
    @Test void semRequisitosObrigatoriosComecaConcluida(){assertEquals(new ProgressoIlha.Resultado(100,true),ProgressoIlha.calcular(0,0));}
    @Test void requisitosPendentesDeixamIlhaIncompleta(){assertEquals(new ProgressoIlha.Resultado(50,false),ProgressoIlha.calcular(2,1));}
    @Test void todosOsRequisitosConcluidosConcluemIlha(){assertEquals(new ProgressoIlha.Resultado(100,true),ProgressoIlha.calcular(3,3));}
    @Test void optionalNaoEntraNaContagemQueOsRepositoriosFornecem(){assertEquals(new ProgressoIlha.Resultado(100,true),ProgressoIlha.calcular(1,1));}
}
