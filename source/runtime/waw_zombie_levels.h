#pragma once
#include <string>

// The zombie-levels mod (World at War; runtime/waw_zombie_levels.cpp): the
// zombies' maps the console loads, so the mod follows a game from its 500
// points. Other titles have no zombies' maps to follow.
namespace zombie_levels
{
    // A map the console was told to load ("map"/"devmap"), by its name.
    void MapStarted(const std::string& level);
}
