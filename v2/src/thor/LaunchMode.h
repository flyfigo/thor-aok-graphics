#pragma once
// P0-3: launcher entry mode, native side. See LaunchMode.java (launcher)
// and src/main.cpp.patch (v2). Original code for OpenAoK / Thor AoK.
//
// The engine already has all three entries: the main menu's single-player
// submenu has New Game (Setup::OpenSingle) and Load (SavedGames file list,
// greyed out when there are no saves), and --load <path> loads a save
// directly. This file only carries the launcher's choice into main():
// launch.cfg (mode=continue/new/load) in the game folder, written by
// LaunchMode.java, read here before the menus open. Android's SDL main
// gets no argv, so a file is used, the same trick as graphics.cfg (v1).
#include <string>

namespace Thor {

enum class LaunchMode { Menu, Continue, New, Load };

// Reads <game-dir>/launch.cfg. Missing file or unknown mode -> Menu.
LaunchMode LoadLaunchMode(const std::string& game_dir);

// The newest .gam in the engine's save folder (HAL::Platform::PrefPath
// ("SaveGame")), or empty when there is none. This is the source of truth
// for Continue; Java only uses it to decide whether the button is bright.
std::string LatestSave();

} // namespace Thor
