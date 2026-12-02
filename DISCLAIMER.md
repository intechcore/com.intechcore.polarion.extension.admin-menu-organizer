**Use this extension in production at your own risk.** Test it on a non-production server first.

## Background

Polarion 2606 showed the Administration menu entries of extensions in a different order after each restart. Polarion 2612 fixed that. The menu follows the order in which each extension declares its pages again.

## What this extension does

The extension changes the order of the menu entries that Polarion already loaded. It does not add entries and does not remove entries.

By default, the extension changes nothing. An administrator can turn on one option: sort the sections of extensions alphabetically. The pages inside each section keep the order that the extension declares.

When the administrator turns the option off, the menu returns to the order that Polarion built at startup.

## Why it is risky

* A future Polarion release can change how it builds the Administration menu. The extension then leaves the menu as Polarion built it, writes a warning to the log, and reports the failure when you save the options.
* The extension changes the menu while Polarion is running. It replaces the whole menu in one step, so a user sees either the previous order or the new one. Reload the page to see the new order.
