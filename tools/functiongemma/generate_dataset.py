#!/usr/bin/env python3
"""
Generate synthetic JSONL training & validation data for fine-tuning
google/functiongemma-270m-it on DevControls custom tools.
"""

from __future__ import annotations

import argparse
import json
import random
from pathlib import Path

TOOL_DECLARATIONS = [
    {
        "name": "launch_app",
        "description": "Launch an installed Android app by name or package.",
        "parameters": {
            "type": "object",
            "properties": {"app_name": {"type": "string", "description": "App name or package"}},
            "required": ["app_name"],
        },
    },
    {
        "name": "check_for_updates",
        "description": "Check for app, dynamic plugin, Play Store, or Android system updates.",
        "parameters": {
            "type": "object",
            "properties": {
                "target": {
                    "type": "string",
                    "description": "Target: devcontrols, dynamic_plugins, system, play_store, or all",
                }
            },
            "required": ["target"],
        },
    },
    {
        "name": "trigger_haptic",
        "description": "Trigger a haptic vibration preset.",
        "parameters": {
            "type": "object",
            "properties": {
                "preset": {"type": "string", "description": "Preset: click, double_click, heavy, tick, or pulse"}
            },
            "required": ["preset"],
        },
    },
    {
        "name": "run_info_probe",
        "description": "Run a read-only device diagnostic probe.",
        "parameters": {
            "type": "object",
            "properties": {
                "probe": {"type": "string", "description": "Probe: adb_detection, a11y_detection, or usb_devices"}
            },
            "required": ["probe"],
        },
    },
    {
        "name": "set_dev_setting",
        "description": "Enable or disable developer settings (dev_options, usb_adb, wireless_adb, never_timeout).",
        "parameters": {
            "type": "object",
            "properties": {
                "setting": {"type": "string", "description": "Setting key"},
                "enabled": {"type": "boolean", "description": "True to enable, false to disable"},
            },
            "required": ["setting", "enabled"],
        },
    },
    {
        "name": "set_privacy_mode",
        "description": "Configure privacy or kiosk modes (kiosk, hide_dev, force_dark, a11y_cloak).",
        "parameters": {
            "type": "object",
            "properties": {
                "mode": {"type": "string", "description": "Mode: kiosk, hide_dev, force_dark, or a11y_cloak"},
                "target_app": {"type": "string", "description": "Optional target app name or package"},
                "enabled": {"type": "boolean", "description": "True to enable, false to disable"},
            },
            "required": ["mode", "enabled"],
        },
    },
    {
        "name": "run_adb_recipe",
        "description": "Run a pre-canned embedded wireless ADB recipe by ID.",
        "parameters": {
            "type": "object",
            "properties": {
                "recipe": {"type": "string", "description": "Recipe ID, e.g. screencap, list_user_apps, foreground"}
            },
            "required": ["recipe"],
        },
    },
]


def _escape(val: object) -> str:
    if isinstance(val, bool):
        return "true" if val else "false"
    return f"<escape>{val}<escape>"


def format_function_call(name: str, args: dict[str, object]) -> str:
    inner = ",".join(f"{k}:{_escape(v)}" for k, v in args.items() if v is not None)
    return f"<start_function_call>call:{name}{{{inner}}}<end_function_call>"


def format_declarations() -> str:
    blocks = []
    for t in TOOL_DECLARATIONS:
        blocks.append(f"<start_function_declaration>{json.dumps(t, separators=(',', ':'))}<end_function_declaration>")
    return "\n".join(blocks)


def build_samples(seed: int = 42, target_count: int = 1600) -> list[dict[str, object]]:
    rng = random.Random(seed)
    apps = ["YouTube", "WhatsApp", "Chrome", "Settings", "Spotify", "Slack", "Terminal", "Gmail", "Maps", "Camera"]
    launch_templates = [
        "Launch {app}",
        "Open {app}",
        "Start {app} app",
        "Can you open {app} for me?",
        "Run {app}",
    ]
    update_cases = [
        ("Check for new updates", "all"),
        ("Any updates available?", "all"),
        ("Check for DevControls updates", "devcontrols"),
        ("Check dynamic plugin updates", "dynamic_plugins"),
        ("Check Android system updates", "system"),
        ("Open Play Store updates", "play_store"),
    ]
    haptic_cases = [
        ("Trigger heavy haptic", "heavy"),
        ("Vibrate with a light tick", "tick"),
        ("Play double click vibration", "double_click"),
        ("Pulse the haptic motor", "pulse"),
        ("Test click haptic", "click"),
    ]
    probe_cases = [
        ("Run adb_detection probe", "adb_detection"),
        ("Check if ADB is detectable", "adb_detection"),
        ("Check accessibility detection", "a11y_detection"),
        ("List connected USB devices", "usb_devices"),
    ]
    dev_setting_cases = [
        ("Enable wireless debugging", "wireless_adb", True),
        ("Turn off wireless adb", "wireless_adb", False),
        ("Enable USB debugging", "usb_adb", True),
        ("Disable USB debugging", "usb_adb", False),
        ("Turn on developer options", "dev_options", True),
        ("Keep screen on forever", "never_timeout", True),
        ("Restore normal screen timeout", "never_timeout", False),
    ]
    privacy_cases = [
        ("Cloak accessibility for {app}", "a11y_cloak", True),
        ("Hide developer options for {app}", "hide_dev", True),
        ("Force dark mode on {app}", "force_dark", True),
        ("Lock kiosk mode to {app}", "kiosk", True),
        ("Stop kiosk mode", "kiosk", False),
    ]
    adb_cases = [
        ("Take an ADB screenshot", "screencap"),
        ("List installed user apps via ADB", "list_user_apps"),
        ("Show current foreground window", "foreground"),
        ("Grab last 200 logcat lines", "logcat_200"),
    ]
    no_tool_cases = [
        ("What can you do?", "I can launch apps, check updates, trigger haptics, run probes, toggle dev settings, and run ADB recipes."),
        ("Explain what Hide Dev does", "Hide Dev temporarily zeroes developer and ADB settings while a target app is in the foreground."),
    ]

    samples: list[dict[str, object]] = []
    decl_text = format_declarations()

    while len(samples) < target_count:
        bucket = rng.choices(
            ["launch", "update", "haptic", "probe", "dev", "privacy", "adb", "chat"],
            weights=[24, 16, 10, 10, 14, 12, 8, 6],
        )[0]

        if bucket == "launch":
            app = rng.choice(apps)
            prompt = rng.choice(launch_templates).format(app=app)
            tool_name, args = "launch_app", {"app_name": app}
            model_out = format_function_call(tool_name, args)
        elif bucket == "update":
            prompt, target = rng.choice(update_cases)
            tool_name, args = "check_for_updates", {"target": target}
            model_out = format_function_call(tool_name, args)
        elif bucket == "haptic":
            prompt, preset = rng.choice(haptic_cases)
            tool_name, args = "trigger_haptic", {"preset": preset}
            model_out = format_function_call(tool_name, args)
        elif bucket == "probe":
            prompt, probe = rng.choice(probe_cases)
            tool_name, args = "run_info_probe", {"probe": probe}
            model_out = format_function_call(tool_name, args)
        elif bucket == "dev":
            prompt, setting, enabled = rng.choice(dev_setting_cases)
            tool_name, args = "set_dev_setting", {"setting": setting, "enabled": enabled}
            model_out = format_function_call(tool_name, args)
        elif bucket == "privacy":
            tpl, mode, enabled = rng.choice(privacy_cases)
            app = rng.choice(apps) if "{app}" in tpl else None
            prompt = tpl.format(app=app) if app else tpl
            tool_name, args = "set_privacy_mode", {"mode": mode, "target_app": app, "enabled": enabled}
            model_out = format_function_call(tool_name, args)
        elif bucket == "adb":
            prompt, recipe = rng.choice(adb_cases)
            tool_name, args = "run_adb_recipe", {"recipe": recipe}
            model_out = format_function_call(tool_name, args)
        else:
            prompt, reply = rng.choice(no_tool_cases)
            tool_name, args = None, {}
            model_out = reply

        text = (
            f"<start_of_turn>developer\n{decl_text}<end_of_turn>\n"
            f"<start_of_turn>user\n{prompt}<end_of_turn>\n"
            f"<start_of_turn>model\n{model_out}<end_of_turn>"
        )
        samples.append({"text": text, "tool_name": tool_name, "args": args, "prompt": prompt})

    return samples


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--out-dir", type=Path, default=Path("tools/functiongemma/data"))
    parser.add_argument("--count", type=int, default=1600)
    args = parser.parse_args()

    args.out_dir.mkdir(parents=True, exist_ok=True)
    samples = build_samples(target_count=args.count)
    split = int(len(samples) * 0.9)

    for name, chunk in [("train.jsonl", samples[:split]), ("val.jsonl", samples[split:])]:
        path = args.out_dir / name
        with path.open("w", encoding="utf-8") as f:
            for row in chunk:
                f.write(json.dumps(row, ensure_ascii=False) + "\n")
    print(f"Wrote {split} train and {len(samples) - split} val samples to {args.out_dir}")


if __name__ == "__main__":
    main()
