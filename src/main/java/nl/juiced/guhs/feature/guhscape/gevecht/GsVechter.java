// STUB golf3: de lead verwijdert dit bij het samenvoegen
package nl.juiced.guhs.feature.guhscape.gevecht;

import net.minecraft.server.level.ServerPlayer;

/** STUB (contract golf 3, owner: gevecht). Every monster/boss entity implements this; players attack it with "Aanvallen". */
public interface GsVechter {
    GsMonsterStats gsStats();

    int gsHp();

    void gsZetHp(int hp);

    default boolean gsAanvalbaar(ServerPlayer p) {
        return true;
    }

    default void gsGeraakt(ServerPlayer door, int schade) {
    }

    default void gsDood(ServerPlayer doder) {
    }
}
