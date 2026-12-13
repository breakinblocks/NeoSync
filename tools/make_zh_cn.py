"""Builds NeoSync's Simplified Chinese lang file from the English source.

Usage (from anywhere):
    python tools/make_zh_cn.py

Reads  src/generated/resources/assets/neosync/lang/en_us.json
Writes src/main/resources/assets/neosync/lang/zh_cn.json

26.3 layout: translations live in src/main/resources (datagen only writes
en_us into src/generated/resources), so our file is never overwritten.

Checks: every English key is translated, no extra keys, and the
formatting placeholders in each translation match the English string
(both positional %s and indexed %1$s / %2$s are handled).
"""

import json
import os
import re
import sys

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
EN = os.path.join(ROOT, "src/generated/resources/assets/neosync/lang/en_us.json")
ZH = os.path.join(ROOT, "src/main/resources/assets/neosync/lang/zh_cn.json")

# ---- Terminology -------------------------------------------------------
# Shell Constructor -> 壳体培育仓 (builds a shell from a genetic sample)
# Shell Storage     -> 壳体存放仓 (stores a shell)
# Shell Container   -> 壳体容器   (Jade category / generic container)
# Shell Selector    -> 壳体选择器 (radial menu)
# Sync Core         -> 同步核心
# FE / tick units stay as in vanilla tech mods.

TRANSLATIONS = {
    "creativetab.neosync": "NeoSync",
    "block.neosync.shell_constructor": "壳体培育仓",
    "block.neosync.shell_storage": "壳体存放仓",
    "block.neosync.treadmill": "跑步机",
    "item.neosync.sync_core": "同步核心",
    "death.attack.neosync.fingerstick": "%s为科学而牺牲",
    "command.neosync.ghostshells.invalid_action": "可用操作：同步、移除、修复",
    "command.neosync.ghostshells.not_found": "%s没有关于应位于%s的壳体的信息",
    "command.neosync.ghostshells.repaired": "已成功在%2$s处修复%1$s的壳体",
    "command.neosync.ghostshells.failed": "无法在%2$s处修复%1$s的壳体，指定坐标处没有壳体容器",
    "command.neosync.ghostshells.removed": "已成功从%1$s的壳体选择器中移除壳体（%2$s）",
    "event.neosync.request.fail.invalid.shell": "所选壳体不属于当前玩家",
    "event.neosync.request.fail.invalid.location.current": "无法在当前位置启动同步流程",
    "event.neosync.request.fail.invalid.location.target": "找不到所选壳体",
    "event.neosync.construction.fail.health": "你的生命值不足，无法执行此操作",
    "event.neosync.construction.fail.occupied": "此壳体容器已被占用",
    "event.neosync.any.fail.undead": "亡灵玩家无法执行此操作",
    "gui.neosync.default.cross_button.title": "关闭",
    "gui.neosync.shell_selector.title": "壳体选择器",
    "gui.neosync.shell_selector.up.title": "上一个世界",
    "gui.neosync.shell_selector.down.title": "下一个世界",
    "gui.neosync.shell_selector.left.title": "上一页",
    "gui.neosync.shell_selector.right.title": "下一页",
    "gui.neosync.shell_selector.progress_percent": "%s%%",
    "gui.neosync.shell_selector.position": "%s，%s，%s",
    "gui.neosync.page_display.pagination": "%s / %s",
    "jade.neosync.owner": "所有者：%s",
    "jade.neosync.progress": "建造中：%s",
    "jade.neosync.color": "颜色：%s",
    "jade.neosync.empty": "空",
    "jade.neosync.powered": "已供能",
    "jade.neosync.unpowered": "未供能",
    "jade.neosync.idle": "空闲",
    "jade.neosync.overheated": "过热",
    "jei.neosync.category.treadmill_energy": "跑步机能源",
    "jei.neosync.energy_per_tick": "%s FE/刻",
    "jei.neosync.info.sync_core": "同步核心是所有壳体设备的关键部件。把它与灰色混凝土合成，可制成壳体培育仓或壳体存放仓。",
    "jei.neosync.info.shell_constructor": "放置壳体培育仓，用跑步机（或任何 FE 能源）为其供能，然后右键点击它，即可用你的基因样本培育一个新壳体。注意：采样过程会造成伤害。",
    "jei.neosync.info.shell_storage": "放置壳体存放仓并为其提供红石信号（或 FE）。门打开时走进去，即可呼出环形壳体菜单，把意识转移到存放的壳体中。",
    "jei.neosync.info.treadmill": "双方块结构。把猪、狼或其他支持的动物引到前方的方块上，它就会产生能量，供附近的壳体培育仓/存放仓消耗。",
    "config.jade.plugin_neosync.shell_container": "壳体容器",
    "config.jade.plugin_neosync.treadmill": "跑步机",
    # ---- Advancements (no English source file; keys kept from upstream zh_cn)
    "advancements.neosync.root.title": "同心多体",
    "advancements.neosync.root.description": "获得一个同步核心，开始你的不死之旅。",
    "advancements.neosync.first_sync.title": "身体之外的体验",
    "advancements.neosync.first_sync.description": "第一次把你的意识同步到一个壳体中。",
    "advancements.neosync.cross_dim_sync.title": "灵魂出窍",
    "advancements.neosync.cross_dim_sync.description": "同步到一个存在于不同维度的壳体中。",
    "advancements.neosync.place_constructor.title": "为了科学",
    "advancements.neosync.place_constructor.description": "放置一个壳体培育仓。实验室已开放。",
    "advancements.neosync.place_storage.title": "灵魂之笼",
    "advancements.neosync.place_storage.description": "放置一个壳体存放仓。一具空身体正在等待。",
    "advancements.neosync.place_treadmill.title": "猪猪瓦特",
    "advancements.neosync.place_treadmill.description": "放置一台跑步机。畜力驱动的工业。",
    # ---- New in 26.x (upstream 26.1 branch) ----------------------------
    "block.neosync.manual_shell_storage": "手动壳体存放仓",
    "block.neosync.zero_point_shell_constructor": "零点壳体培育仓",
    "block.neosync.zero_point_shell_storage": "零点壳体存放仓",
    "item.neosync.guide": "NeoSync 指南",
    "command.neosync.anchor.removed": "已从%s移除%s个重生锚点",
    "command.neosync.anchor.set": "已为%s在%s的%s设置重生锚点",
    "command.neosync.anchor.set.temporary": "已为%s在%s的%s设置一次性重生锚点",
    "command.neosync.anchor.ensure.skipped": "%s已有可同步的壳体，未设置锚点",
    "command.neosync.anchor.list.empty": "%s没有设置任何重生锚点",
    "command.neosync.anchor.list.entry": "%s在%s的%s设有重生锚点",
    "command.neosync.anchor.list.entry.temporary": "%s在%s的%s设有一次性重生锚点",
    "command.neosync.purge.result": "已从%3$s清除%1$s的%2$s个壳体",
    "command.neosync.purge.result_all": "已清除%1$s的全部%2$s个壳体",
    "command.neosync.select.no_shells": "%s没有可同步的壳体",
    "command.neosync.select.opened": "已为%s名玩家打开壳体选择器",
    "gui.neosync.shell_selector.location": "%s（%s）",
    "gui.neosync.shell_selector.manual": "手动",
    "gui.neosync.shell_selector.rename.hint": "回车保存，Esc 取消",
    "gui.neosync.shell_selector.rename.placeholder": "壳体名称",
    "gui.neosync.shell_selector.rename.prompt": "右键重命名",
    "gui.neosync.shell_selector.rename.title": "重命名壳体",
    "jei.neosync.info.guide": "NeoSync 指南涵盖整个壳体流程：从合成同步核心到在身体之间同步，以及命令、配置和模组联动。用书和三份红石合成，或在任意 NeoSync 物品上按住 GuideME 热键即可跳到对应页面。",
    "jei.neosync.info.manual_shell_storage": "一种壳体存放仓：其中存放的壳体在你死亡时不会被自动选中。适合给专用于某项工作的身体使用。走进去即可像其他存放仓一样手动同步进去。",
    "jei.neosync.info.zero_point_shell_constructor": "由零点能驱动的壳体培育仓。无需外部供能，立即完成新壳体的培育。采样过程仍会造成伤害。潜行并用染料右键可为青色镶边重新着色；其中培育的壳体在壳体菜单中也会采用该颜色。",
    "jei.neosync.info.zero_point_shell_storage": "由零点能驱动的壳体存放仓。无需红石或 FE；靠近时门自动打开，存放的壳体永不衰变。潜行并用染料右键可为青色镶边及其中存放的壳体重新着色。",
}

PLACEHOLDER = re.compile(r"%(?:\d+\$)?[a-zA-Z%]")


def placeholders(text):
    # %% is a literal percent sign, not an argument
    return sorted(
        (m.group(0) for m in PLACEHOLDER.finditer(text) if m.group(0) != "%%")
    )


def main():
    with open(EN, encoding="utf-8") as f:
        en = json.load(f)

    missing = [k for k in en if k not in TRANSLATIONS]
    extra = [k for k in TRANSLATIONS if k not in en and not k.startswith("advancements.")]
    if missing or extra:
        if missing:
            print("Missing translations:", *missing, sep="\n  ")
        if extra:
            print("Extra keys:", *extra, sep="\n  ")
        sys.exit(1)

    bad = []
    for key, value in en.items():
        ep, zp = placeholders(value), placeholders(TRANSLATIONS[key])
        # %s arguments may be re-ordered with %1$s / %2$s; compare counts only
        if len(ep) != len(zp):
            bad.append(f"{key}: en={ep} zh={zp}")
    if bad:
        print("Placeholder mismatch:", *bad, sep="\n  ")
        sys.exit(1)

    with open(ZH, "w", encoding="utf-8", newline="\n") as f:
        json.dump(TRANSLATIONS, f, ensure_ascii=False, indent=2)
        f.write("\n")

    print(f"OK: {len(TRANSLATIONS)} keys ({len(en)} from en_us + "
          f"{len(TRANSLATIONS) - len(en)} advancements), placeholders checked")
    print(f"Written: {ZH}")


if __name__ == "__main__":
    main()
