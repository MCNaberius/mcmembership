package io.github.mcnaberius.mcmembership.bukkit.commands;

import org.bukkit.command.Command;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Checks that a player hears only about what they may use. */
class HelpVisibilityTest {

    private final Player player = mock(Player.class);

    @Test
    void helpNamesOnlyWhatThePlayerMayUse() {
        when(player.hasPermission(MembershipPermissions.USE)).thenReturn(true);

        String help = answerTo("help");

        assertTrue(help.contains("/membership - "), help);
        for (String hidden : List.of("version", "grant", "revoke", "title create", "history", "received")) {
            assertFalse(help.contains(hidden), help);
        }
    }

    private String answerTo(String... args) {
        new MembershipCommand(null, null, new TitleCommands(null, List::of, null), null, null).onCommand(player, mock(Command.class), "membership", args);
        ArgumentCaptor<String> sent = ArgumentCaptor.forClass(String.class);
        verify(player, atLeastOnce()).sendMessage(sent.capture());
        return String.join("\n", sent.getAllValues());
    }

    @Test
    void aPlayerIsOfferedNoOperatorCommandAndMayRunNone() {
        when(player.hasPermission(MembershipPermissions.TITLES)).thenReturn(true);
        MembershipCommand command =
                new MembershipCommand(null, null, new TitleCommands(null, List::of, null), null, null);

        assertEquals(List.of("titles", "help"), command.onTabComplete(player, null, "membership", new String[] {""}));
        assertEquals(List.of(), command.onTabComplete(player, null, "membership", new String[] {"title", ""}));
        assertTrue(answerTo("grant", "someone", "vip").contains("permission"));
    }
}
