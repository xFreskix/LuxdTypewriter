<div align="center">

# LuxdTypewriter

**Show your Typewriter dialogues through the LuxDialogues interface.**

[![Build](https://github.com/xFreskix/LuxdTypewriter/actions/workflows/build.yml/badge.svg)](https://github.com/xFreskix/LuxdTypewriter/actions/workflows/build.yml)
[![Release](https://img.shields.io/github/v/release/xFreskix/LuxdTypewriter)](https://github.com/xFreskix/LuxdTypewriter/releases/latest)
[![License](https://img.shields.io/github/license/xFreskix/LuxdTypewriter)](LICENSE)

[Download](https://github.com/xFreskix/LuxdTypewriter/releases/latest) · [Report a bug](https://github.com/xFreskix/LuxdTypewriter/issues) · [Support the project](https://ko-fi.com/xfreskix)

![A guard asks the player for help](.github/assets/demo.gif)

</div>

LuxdTypewriter is a [Typewriter](https://modrinth.com/plugin/typewriter) extension. You write the story in the Typewriter panel as usual, and players see it in a [LuxDialogues](https://wiki.aselstudios.com/luxdialogues/first-install) window instead of the chat.

## Features

- **Full conversations:** several pages, answers, pauses and pages that advance on their own.
- **Real Typewriter entries:** criteria, modifiers and triggers work on dialogues and on each answer.
- **Your own look:** reusable styles for images, colours, sounds, typing speed and exit rules.
- **Works both ways:** play dialogues written in LuxDialogues' own YAML files, or start Typewriter sequences from them.
- **Cinematics:** show dialogue pages on a cinematic timeline.
- **NPCs:** works with Typewriter's Entity NPCs. With Citizens, NPCs stand still while they talk.

| Answers | Quests |
| :---: | :---: |
| ![A blacksmith with three answers](.github/assets/answers.png) | ![A quest reward in a dialogue](.github/assets/quest.png) |

## Requirements

| | Version |
| --- | --- |
| Typewriter | `0.9.0-beta-178`, with its Entity extension |
| LuxDialogues | `4.1.3` or newer. `4.1.8` is recommended, especially on Minecraft 26.4.1 |
| Citizens | Optional, with Typewriter's Citizens extension |

LuxdTypewriter 1.4.1 was tested with LuxDialogues 4.1.8 on Minecraft 1.21.11, 26.1.2, 26.3, 26.4 and 26.4.1.

> [!IMPORTANT]
> The Typewriter version must match exactly, or the extension will not load. Each [release](https://github.com/xFreskix/LuxdTypewriter/releases) says which one it was built for.

## Installation

1. Install Typewriter and LuxDialogues.
2. Download the jar from the [latest release](https://github.com/xFreskix/LuxdTypewriter/releases/latest).
3. Put it in `plugins/Typewriter/extensions`, next to the Entity extension.
4. Restart the server.
5. Run `/tw luxtw debug` in game to check that LuxDialogues is available.

## Your first dialogue

1. Create a `lux_dialogue` entry in the Typewriter panel.
2. Choose its speaker and add the pages.
3. Add answers to a page if the player has to choose, and set what each one triggers.
4. Trigger it from any event, such as an NPC interaction.

To try it without running the story, use `/tw luxtw preview <entry>`.

## Entries

<details>
<summary>All entries</summary>

| Entry | What it does |
| --- | --- |
| `lux_dialogue` | A full conversation with pages and answers |
| `lux_message` | A single message with no answers |
| `lux_option` | A single question with answers |
| `lux_dialogue_ref` | Plays a LuxDialogues YAML dialogue as a step |
| `lux_dialogue_cinematic` | Shows pages on a cinematic timeline |
| `lux_style` | Reusable look and behaviour |
| `lux_advance_dialogue` | Advances the dialogue as if the player clicked |
| `lux_redirect_dialogue` | Redirects the open dialogue to a YAML dialogue |
| `lux_stop_dialogue` | Closes the open dialogue |
| `on_lux_dialogue_start` | Runs when a dialogue opens |
| `on_lux_dialogue_stop` | Runs when a dialogue closes |
| `on_lux_answer` | Runs when a player selects an answer |
| `in_lux_dialogue_fact` | Is 1 while the player is in a dialogue |
| `lux_dialogue_audience` | Players who are in a dialogue |
| `lux_in_dialogue_activity` | Pauses an NPC while a player talks to it |
| `lux_state_variable` | The player's dialogue state as text |

</details>

## Commands

| Command | What it does | Permission |
| --- | --- | --- |
| `/tw luxtw preview <entry>` | Shows a dialogue without running it | `luxdtypewriter.preview` |
| `/tw luxtw verify` | Checks the project for problems | `luxdtypewriter.debug` |
| `/tw luxtw debug` | Shows LuxDialogues, Citizens and your session | `luxdtypewriter.debug` |
| `/tw luxtw trace` | Logs your own dialogues to the console | `luxdtypewriter.debug` |

All of them also need `luxdtypewriter.command`.

## Good to know

- Bold, italics and gradients show their tags while the text is typing in `MINI_MESSAGE` mode. The default, `TYPING_SAFE`, avoids this by keeping only plain colours.
- If a long answer does not fit in its box, set `answerMaxLength` in the style. It is then shortened instead of running over the edge.

## Building

```bash
./gradlew build
```

The jar is created in `core/build/libs`. The build uses Java 21.

## Contributing

Bug reports and pull requests are welcome. For a bug, please include:

- Your Minecraft, Typewriter and LuxDialogues versions.
- The output of `/tw luxtw debug`.
- Any errors from the console.

## Support

LuxdTypewriter is free. If it helps your server, you can support its development on [Ko-fi](https://ko-fi.com/xfreskix).

## License

LuxdTypewriter is released under the [GPL-3.0](LICENSE) license. It is a community project and is not affiliated with Typewriter or LuxDialogues.
