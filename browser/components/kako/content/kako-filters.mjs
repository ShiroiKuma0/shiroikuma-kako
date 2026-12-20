/* This Source Code Form is subject to the terms of the Mozilla Public
 * License, v. 2.0. If a copy of the MPL was not distributed with this
 * file, You can obtain one at http://mozilla.org/MPL/2.0/. */

/*
 * <kako-filters> -- the one look of every list that is narrowed: a search
 * field with the count, a share bar, a row of what is on, and a panel that
 * folds out under it with one line of chips per group.
 *
 * It filters nothing. A screen hands over its groups and counts and is told
 * what was typed and what was chosen:
 *
 *   el.screen = "config";                 // the key its state is kept under
 *   el.hintL10nId = "…";                  // a message with .placeholder
 *   el.defaultPins = ["sort:site"];
 *   <… slot="beside">                     // a button of the screen's own
 *   el.setState({ found, total, groups, share });
 *   el.addEventListener("kako-filter-query", e => e.detail);          // text
 *   el.addEventListener("kako-filter-choose", e => e.detail.group, e.detail.chip);
 *
 * A group is { id, l10nId, icon, chosen, def, chips }, a chip
 * { id, l10nId | label, role, count }. `role` names a colour role
 * (filter_boolean); `share` names the group the share bar is drawn from.
 *
 * What it remembers -- fold state, size, pins, order -- is a preference
 * `kako.filters.<screen>.<key>` where the document may read preferences, and
 * the document's own storage where it may not (about:logins).
 */

const SHEET = "chrome://browser/content/kako/kako-filters.css";
const L10N_FILE = "kako.ftl";
const DRAG_TYPE = "text/x-kako-filter-chip";

function make(tag, cls, l10nId) {
  let node = document.createElement(tag);
  if (cls) {
    node.className = cls;
  }
  if (l10nId) {
    node.setAttribute("data-l10n-id", l10nId);
  }
  return node;
}

class KakoFilters extends HTMLElement {
  screen = "list";
  defaultPins = [];
  #hint = "";

  #state = { found: 0, total: null, groups: [], share: null };
  #built = false;
  #drag = null;
  #parts = {};

  connectedCallback() {
    if (this.#built) {
      return;
    }
    this.#built = true;
    let root = this.attachShadow({ mode: "open" });
    try {
      if (!document.kakoFiltersL10n) {
        document.kakoFiltersL10n = true;
        document.l10n.addResourceIds([L10N_FILE]);
      }
      document.l10n.connectRoot(root);
    } catch (e) {
      console.error("kako-filters: no localization", e);
    }

    let link = make("link");
    link.rel = "stylesheet";
    link.href = SHEET;

    let field = make("div", "field");
    // No type attribute: the fork's own sheet frames every input that names
    // one, and this field's frame is the box around it.
    let input = make("input");
    input.setAttribute("part", "input");
    input.setAttribute("data-l10n-attrs", "placeholder");
    if (this.#hint) {
      input.setAttribute("data-l10n-id", this.#hint);
    }
    // Not a <button>: the fork's sheet draws every button as a pill.
    let clear = make("span", "clear", "kako-filter-clear");
    clear.setAttribute("role", "button");
    clear.tabIndex = 0;
    clear.hidden = true;
    let count = make("span", "count");
    let found = make("b", "found");
    let total = make("span", "total");
    count.append(found, total);
    field.append(make("span", "glass"), input, clear, count);
    // A screen's own button that belongs beside the field.
    let top = make("div", "top");
    let beside = make("slot");
    beside.name = "beside";
    top.append(field, beside);

    let share = make("div", "share");
    share.hidden = true;

    let row = make("div", "row");
    let tokens = make("div", "tokens");
    let fold = make("button", "fold", "kako-filter-fold");
    fold.type = "button";
    let badge = make("span", "badge");
    badge.hidden = true;
    fold.append(make("span", "chevron"), badge);
    row.append(tokens, fold);

    let panel = make("div", "panel");
    let lines = make("div", "lines");
    let foot = make("div", "foot");
    let size = make("button", "pill size");
    size.type = "button";
    size.hidden = true;
    let help = make("span", "help", "kako-filter-help");
    let clearAll = make("button", "pill clear-all", "kako-filter-clear-all");
    clearAll.type = "button";
    foot.append(size, help, clearAll);
    panel.append(lines, foot);

    root.append(link, top, share, row, panel);
    this.#parts = {
      input,
      clear,
      found,
      total,
      share,
      tokens,
      fold,
      badge,
      panel,
      lines,
      size,
    };

    input.addEventListener("input", () => {
      this.#emit("kako-filter-query", input.value);
      this.#renderClear();
    });
    clear.addEventListener("click", () => this.clearAll());
    clearAll.addEventListener("click", () => this.clearAll());
    fold.addEventListener("click", () => {
      this.#set("open", this.#open ? "0" : "1");
      this.#render();
    });
    size.addEventListener("click", () => {
      this.#set("wide", this.#wide ? "0" : "1");
      this.#render();
    });

    // A chip let go over the row is pinned; a pinned chip let go over the
    // panel is no longer pinned.
    for (let [zone, pin] of [
      [row, true],
      [panel, false],
    ]) {
      zone.addEventListener("dragover", e => {
        if (this.#drag && (pin || this.#drag.pinned)) {
          e.preventDefault();
        }
      });
      zone.addEventListener("drop", e => {
        if (!this.#drag) {
          return;
        }
        e.preventDefault();
        let key = this.#drag.group + ":" + this.#drag.chip;
        let pins = this.#pins.filter(p => p != key);
        if (pin) {
          let over = e.target.closest?.(".chip[data-pin]");
          let at = over ? pins.indexOf(over.dataset.pin) : -1;
          pins.splice(at < 0 ? pins.length : at, 0, key);
        }
        this.#set("pins", pins.join(","));
        this.#drag = null;
        this.#render();
      });
    }

    new ResizeObserver(() => this.#renderSize()).observe(lines);
    this.#render();
  }

  /** A message with a .placeholder; it may be named after the element is in. */
  get hintL10nId() {
    return this.#hint;
  }

  set hintL10nId(id) {
    this.#hint = id;
    this.#parts.input?.setAttribute("data-l10n-id", id);
  }

  /** The field itself, for a screen whose own code reads or focuses it. */
  get input() {
    return this.#parts.input;
  }

  get value() {
    return this.#parts.input?.value ?? "";
  }

  set value(text) {
    if (this.#parts.input && this.#parts.input.value != text) {
      this.#parts.input.value = text;
      this.#renderClear();
    }
  }

  focus() {
    this.#parts.input?.focus();
  }

  // For a template that hands the state over as a property.
  set state(state) {
    this.setState(state);
  }

  setState(state) {
    this.#state = { ...this.#state, ...state };
    if (this.#built) {
      this.#render();
    }
  }

  /** Empties the field and puts every group back on its default. */
  clearAll() {
    if (this.value) {
      // As if it had been emptied by hand: a screen may listen to the field
      // itself, and the field's own listener sends the query.
      this.#parts.input.value = "";
      this.#parts.input.dispatchEvent(new Event("input", { bubbles: true }));
    }
    for (let group of this.#state.groups) {
      if (group.chosen != group.def) {
        this.#choose(group, group.def);
      }
    }
    this.#renderClear();
  }

  // ----- what is remembered ------------------------------------------------

  #key(name) {
    return "kako.filters." + this.screen + "." + name;
  }

  #get(name) {
    try {
      if (typeof Services != "undefined" && Services.prefs) {
        return Services.prefs.getStringPref(this.#key(name), "") || null;
      }
      return window.localStorage.getItem(this.#key(name));
    } catch (e) {
      return this.#memory.get(name) ?? null;
    }
  }

  #set(name, value) {
    this.#memory.set(name, value);
    try {
      if (typeof Services != "undefined" && Services.prefs) {
        Services.prefs.setStringPref(this.#key(name), value);
      } else {
        window.localStorage.setItem(this.#key(name), value);
      }
    } catch (e) {
      // Kept for this page only.
    }
  }

  #memory = new Map();

  get #open() {
    return (this.#memory.get("open") ?? this.#get("open")) == "1";
  }

  get #wide() {
    return (this.#memory.get("wide") ?? this.#get("wide")) == "1";
  }

  get #pins() {
    let stored = this.#memory.get("pins") ?? this.#get("pins");
    let pins = stored == null ? this.defaultPins : stored.split(",");
    return pins.filter(pin => pin && this.#find(pin));
  }

  #find(pin) {
    let [groupId, chipId] = pin.split(":");
    let group = this.#state.groups.find(g => g.id == groupId);
    let chip = group?.chips.find(c => c.id == chipId);
    return chip ? { group, chip } : null;
  }

  #ordered(group) {
    let stored = this.#memory.get("order." + group.id) ?? this.#get("order." + group.id);
    if (!stored) {
      return group.chips;
    }
    let order = stored.split(",");
    let place = chip => {
      let at = order.indexOf(chip.id);
      return at < 0 ? order.length + group.chips.indexOf(chip) : at;
    };
    return [...group.chips].sort((a, b) => place(a) - place(b));
  }

  // ----- drawing -----------------------------------------------------------

  #emit(name, detail) {
    this.dispatchEvent(new CustomEvent(name, { detail, bubbles: true, composed: true }));
  }

  #choose(group, chipId) {
    this.#emit("kako-filter-choose", { group: group.id, chip: chipId });
  }

  #colour(node, role) {
    node.style.setProperty("--c", `var(--kako-${role || "filter_base"}, currentColor)`);
  }

  #label(node, chip) {
    if (chip.l10nId) {
      node.setAttribute("data-l10n-id", chip.l10nId);
    } else {
      node.textContent = chip.label ?? chip.id;
    }
  }

  /**
   * @param {object} group
   * @param {object} chip
   * @param {object} how
   * @param {boolean} how.on thick frame and glow
   * @param {boolean} how.count show the chip's count
   * @param {boolean} how.close a token: a click puts the group back on its default
   * @param {boolean} how.pinned it stands in the row
   */
  #chip(group, chip, { on = false, count = false, close = false, pinned = false } = {}) {
    let node = make("button", "chip");
    node.type = "button";
    node.classList.toggle("on", on);
    this.#colour(node, chip.role);
    let label = make("span", "label");
    this.#label(label, chip);
    node.append(label);
    if (count && chip.count != null) {
      let number = make("b", "number");
      number.textContent = chip.count;
      node.append(number);
    }
    if (close) {
      node.append(make("span", "x"));
    }
    node.addEventListener("click", () => {
      let next = close || (on && chip.id != group.def) ? group.def : chip.id;
      if (next != group.chosen) {
        this.#choose(group, next);
      }
    });
    if (!close) {
      node.draggable = true;
      if (pinned) {
        node.dataset.pin = group.id + ":" + chip.id;
      }
      node.addEventListener("dragstart", e => {
        this.#drag = { group: group.id, chip: chip.id, pinned };
        e.dataTransfer.setData(DRAG_TYPE, group.id + ":" + chip.id);
        e.dataTransfer.effectAllowed = "move";
      });
      node.addEventListener("dragend", () => {
        this.#drag = null;
      });
      if (!pinned) {
        // Let go over a chip of its own line: it takes that chip's place.
        node.addEventListener("dragover", e => {
          if (this.#drag && !this.#drag.pinned && this.#drag.group == group.id) {
            e.preventDefault();
            e.stopPropagation();
          }
        });
        node.addEventListener("drop", e => {
          if (!this.#drag || this.#drag.pinned || this.#drag.group != group.id) {
            return;
          }
          e.preventDefault();
          e.stopPropagation();
          let order = this.#ordered(group)
            .map(c => c.id)
            .filter(id => id != this.#drag.chip);
          order.splice(order.indexOf(chip.id), 0, this.#drag.chip);
          this.#set("order." + group.id, order.join(","));
          this.#drag = null;
          this.#render();
        });
      }
    }
    return node;
  }

  #render() {
    let { found, total, groups, share } = this.#state;
    let p = this.#parts;
    p.found.textContent = found ?? "";
    p.total.textContent = total == null ? "" : " / " + total;

    // The share bar: one segment per chip of the group that has a count.
    let shareGroup = groups.find(g => g.id == share);
    let segments = (shareGroup?.chips ?? []).filter(
      c => c.id != shareGroup.def && c.count > 0
    );
    p.share.hidden = !segments.length;
    p.share.replaceChildren(
      ...segments.map(chip => {
        let seg = make("span", "segment");
        seg.setAttribute("role", "button");
        seg.tabIndex = 0;
        this.#colour(seg, chip.role);
        seg.style.setProperty("flex-grow", chip.count);
        let on = shareGroup.chosen == chip.id;
        seg.classList.toggle("on", on);
        seg.classList.toggle("off", shareGroup.chosen != shareGroup.def && !on);
        let name = make("span", "name");
        this.#label(name, chip);
        let number = make("b");
        number.textContent = chip.count;
        let bubble = make("span", "bubble");
        bubble.append(name, number);
        seg.append(bubble);
        seg.addEventListener("click", () =>
          this.#choose(shareGroup, on ? shareGroup.def : chip.id)
        );
        return seg;
      })
    );

    // The row: what is on; with nothing on, the pinned chips.
    let on = groups.filter(g => g.chosen != g.def);
    let row = on.map(group => {
      let chip = group.chips.find(c => c.id == group.chosen);
      return chip && this.#chip(group, chip, { on: true, close: true });
    });
    if (!on.length) {
      row = this.#pins.map(pin => {
        let { group, chip } = this.#find(pin);
        return this.#chip(group, chip, { pinned: true });
      });
    }
    p.tokens.replaceChildren(...row.filter(Boolean));
    p.badge.hidden = !on.length;
    p.badge.textContent = on.length;

    let open = this.#open;
    p.fold.classList.toggle("on", open);
    p.panel.hidden = !open;
    p.panel.classList.toggle("wide", this.#wide);
    p.lines.replaceChildren(
      ...groups.map(group => {
        let line = make("div", "line");
        let name = make("span", "group");
        name.append(make("span", "icon " + (group.icon ?? "sort")));
        name.append(make("span", "", group.l10nId));
        let chips = make("div", "chips");
        chips.append(
          ...this.#ordered(group).map(chip =>
            this.#chip(group, chip, { on: chip.id == group.chosen, count: true })
          )
        );
        line.append(name, chips);
        return line;
      })
    );
    p.size.setAttribute(
      "data-l10n-id",
      this.#wide ? "kako-filter-less" : "kako-filter-all"
    );
    this.#renderSize();
    this.#renderClear();
  }

  // The pill "All" is there only while a line does not fit.
  #renderSize() {
    let p = this.#parts;
    let cut = [...p.lines.querySelectorAll(".chips")].some(
      c => c.scrollWidth > c.clientWidth + 1
    );
    p.size.hidden = !(this.#wide || cut);
  }

  #renderClear() {
    let filtered =
      !!this.value || this.#state.groups.some(g => g.chosen != g.def);
    this.#parts.clear.hidden = !filtered;
  }
}

if (!customElements.get("kako-filters")) {
  customElements.define("kako-filters", KakoFilters);
}
