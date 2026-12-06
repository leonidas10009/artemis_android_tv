package com.limelight.utils;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class HostCommandTest {

    @Test
    public void classifiesSpanishPowerCommands() {
        assertEquals(HostCommand.Kind.SHUTDOWN, HostCommand.classify("Apagar PC"));
        assertEquals(HostCommand.Kind.RESTART, HostCommand.classify("Reiniciar PC"));
        assertEquals(HostCommand.Kind.SLEEP, HostCommand.classify("Suspender"));
        assertEquals(HostCommand.Kind.LOGOFF, HostCommand.classify("Cerrar sesión"));
        assertEquals(HostCommand.Kind.LOCK, HostCommand.classify("Bloquear equipo"));
        assertEquals(HostCommand.Kind.CANCEL_SHUTDOWN, HostCommand.classify("Cancelar apagado"));
    }

    @Test
    public void cancelCommandIsNeverClassifiedAsShutdown() {
        assertEquals(HostCommand.Kind.CANCEL_SHUTDOWN, HostCommand.classify("Cancel shutdown"));
        assertEquals(HostCommand.Kind.CANCEL_SHUTDOWN, HostCommand.classify("shutdown /a"));
        assertEquals(HostCommand.Kind.CANCEL_SHUTDOWN, HostCommand.classify("Abortar reinicio"));
    }

    @Test
    public void doesNotReuseAnIndexForTwoActions() {
        List<HostCommand> commands = HostCommand.classifyAll(Arrays.asList(
                "Cancelar apagado", "Apagar PC", "Reiniciar PC"));

        assertEquals(3, commands.size());
        assertEquals(HostCommand.Kind.CANCEL_SHUTDOWN, commands.get(0).kind);
        assertEquals(0, commands.get(0).index);
        assertEquals(HostCommand.Kind.SHUTDOWN, commands.get(1).kind);
        assertEquals(1, commands.get(1).index);
        assertEquals(HostCommand.Kind.RESTART, commands.get(2).kind);
        assertEquals(2, commands.get(2).index);
    }

    @Test
    public void keepsHostIndicesWhenReordering() {
        List<HostCommand> commands = HostCommand.classifyAll(Arrays.asList(
                "Bubbles", "Reiniciar", "Apagar"));

        assertEquals("Apagar", commands.get(0).label);
        assertEquals(2, commands.get(0).index);
        assertEquals("Reiniciar", commands.get(1).label);
        assertEquals(1, commands.get(1).index);
        assertEquals("Bubbles", commands.get(2).label);
        assertEquals(0, commands.get(2).index);
    }

    @Test
    public void unknownCommandsAreKept() {
        List<HostCommand> commands = HostCommand.classifyAll(Arrays.asList("Bubbles", "Abrir navegador"));
        assertEquals(2, commands.size());
        assertTrue(commands.stream().allMatch(c -> c.kind == HostCommand.Kind.OTHER));
    }

    @Test
    public void screenCommandIsNotTreatedAsPcShutdown() {
        assertEquals(HostCommand.Kind.OTHER, HostCommand.classify("Apagar pantalla"));
        assertEquals(HostCommand.Kind.OTHER, HostCommand.classify("Turn off screen"));
    }

    @Test
    public void ignoresNullAndEmptyHostCommands() {
        List<HostCommand> commands = HostCommand.classifyAll(Arrays.asList("Apagar", null, "  "));
        assertEquals(1, commands.size());
        assertEquals(0, commands.get(0).index);
    }
}
