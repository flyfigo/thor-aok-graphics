// P0-3 implementation. See LaunchMode.h for the design note.
#include "LaunchMode.h"

#include <algorithm>
#include <filesystem>
#include <fstream>

#include "hal/Platform.h"

namespace Thor {
namespace fs = std::filesystem;

LaunchMode LoadLaunchMode(const std::string& game_dir) {
    std::ifstream in(game_dir + "/launch.cfg");
    if (!in) return LaunchMode::Menu;
    std::string line;
    while (std::getline(in, line)) {
        if (line.rfind("mode=", 0) != 0) continue;
        const std::string mode = line.substr(5);
        if (mode == "continue") return LaunchMode::Continue;
        if (mode == "new") return LaunchMode::New;
        if (mode == "load") return LaunchMode::Load;
        return LaunchMode::Menu;
    }
    return LaunchMode::Menu;
}

std::string LatestSave() {
    const std::string dir = HAL::Platform::PrefPath("SaveGame");
    if (dir.empty()) return {};
    std::error_code ec;
    if (!fs::is_directory(dir, ec)) return {};
    std::string best;
    fs::file_time_type best_time{};
    for (const auto& entry : fs::directory_iterator(dir, ec)) {
        if (ec || !entry.is_regular_file()) continue;
        const std::string ext = entry.path().extension().string();
        if (ext != ".gam" && ext != ".mgl") continue;
        std::error_code tec;
        const auto t = fs::last_write_time(entry.path(), tec);
        if (tec) continue;
        if (best.empty() || t > best_time) {
            best = entry.path().string();
            best_time = t;
        }
    }
    return best;
}

} // namespace Thor
