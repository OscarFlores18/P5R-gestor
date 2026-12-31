"use client";

import { useEffect, useState } from "react";
import { motion } from "framer-motion";
import { settings } from "./almacen";
import { useMoney, walletText } from "./dinero";
import { Guide } from "./camp";
import { F, frames } from "./p3r";
import { MENU_FONT, useIsMobile, useStageScale } from "./shared";

export interface MenuItem {
  label: string;
  screen: string;
  width: number;   // of the label in the menu font, in em
  slot: keyof typeof SLOTS;
  help: string;
}

// ── GAME DATA ─────────────────────────────────────────────────────────────────

type Tri = [number, number, number, number, number, number];

// DT_UILayout_CampRoot (angle, scale, x) + DT_UITriangularCursor_CampRoot (white / red).
const SLOTS = {
  skill:    { x: 0,  y: 0,   angle: -28, scale: 0.65, white: [204, -135, 173, -12, -109, 69], red: [213, -137, 178, -13, -131, 69] },
  item:     { x: 42, y: 78,  angle: -15, scale: 0.6,  white: [189, -105, 123, 40, -166, 49],  red: [217, -106, 135, 37, -212, 58], back: true },
  persona:  { x: 37, y: 164, angle: -20, scale: 0.6,  white: [275, -146, 219, 38, -248, 56],  red: [284, -126, 220, 54, -247, 55] },
  status:   { x: 58, y: 246, angle: -1,  scale: 0.65, white: [240, -89, 158, 39, -232, 58],   red: [252, -89, 168, 42, -233, 53], back: true },
  commu:    { x: 70, y: 324, angle: -8,  scale: 0.6,  white: [297, -77, 205, 62, -306, 31],   red: [283, -90, 198, 53, -311, 44] },
  calendar: { x: 30, y: 398, angle: -4,  scale: 0.61, white: [354, -92, 241, 63, -312, 41],   red: [358, -76, 245, 75, -290, 40] },
  system:   { x: 55, y: 480, angle: 10,  scale: 0.6,  white: [318, -24, 101, 113, -288, -53], red: [322, -43, 111, 108, -300, -40], back: true },
} satisfies Record<string, { x: number; y: number; angle: number; scale: number; white: Tri; red: Tri; back?: boolean }>;

// DT_CampParamTop
const ITEM_FRAMES = 24, ITEM_INTERVAL = 2, ITEM_DIST = -50;
const WHITE_WAIT = 20, RED_WAIT = 28, CURSOR_FRAMES = 10;

// UIM_UI_Camp_Cursor_In_Bounce: x offset per frame, relative to where it rests
const BOUNCE = [-20, -10, 0, 10, 2.5, -5, -2.5, 0];
// UIM_UI_Camp_Cursor_On: growth per frame (24-frame loop, still from frame 8 on)
const PULSE = [0, 9.8, 16.5, 20.6, 22.6, 23.2, 17.2, 6, 0].map(v => 1 + v / 232);

const ORIGIN = { x: 930, y: 404 };
const FONT_SIZE = 132;          // the game's words at scale 1
const SPACING = -0.065;         // em
const CHOSEN_WIDTH = 375;       // the chosen word grows to scale 1, or up to this width
const FRONT = "#6af0fa", BACK = "#2cb9f6", PINK = "#fb7fe9";

const pct = (i: number, n: number) => ((i / n) * 100).toFixed(2);

export const CURSOR_CSS = `
  @keyframes p3r-item { from { transform: translateX(${ITEM_DIST}px); opacity: 0; } }
  @keyframes p3r-cursor-in { from { transform: scale(0); } }
  @keyframes p3r-bounce { ${BOUNCE.map((v, i) => `${pct(i, 7)}% { transform: translateX(${v}px); }`).join(" ")} }
  @keyframes p3r-pulse { ${PULSE.map((v, i) => `${pct(i, 24)}% { transform: scale(${v.toFixed(4)}); }`).join(" ")} 100% { transform: scale(1); } }
`;
const UP2 = "cubic-bezier(0.5, 1, 0.89, 1)";

// The letters of the game are cut a little unevenly
const uneven = (label: string) => [...label].map((_, i) => [0, -1.6, 1.2, -0.6, 1.8, -1.2][(i * 5 + label.length) % 6]).join(" ");

// ── WALLET ────────────────────────────────────────────────────────────────────

const mask = (src: string): React.CSSProperties => {
  const m = `url(/p3r/menu/${src}.png) 0 0 / 100% 100% no-repeat`;
  return { mask: m, WebkitMask: m, background: "#000" };
};

function Wallet({ mobile = false }: { mobile?: boolean }) {
  const { amount: text, label } = walletText(useMoney());
  const digits = /^[\d,]+$/.test(text);
  return (
    <motion.div
      initial={{ opacity: 0, x: -40 }} animate={{ opacity: 1, x: 0 }} transition={frames(10, 8)}
      style={{ position: mobile ? "relative" : "absolute", left: mobile ? undefined : 168, top: mobile ? undefined : 56, minWidth: mobile ? 0 : 256, width: mobile ? "fit-content" : undefined, height: mobile ? "auto" : 100, background: "#fff", border: "2px solid #1c1c1c", padding: mobile ? "10px 14px 8px 12px" : "16px 20px 0 15px", pointerEvents: "none" }}
    >
      <div style={{ display: "flex", alignItems: "center", height: mobile ? 30 : 36 }}>
        <div style={{ ...mask("yen"), width: mobile ? 24 : 30, height: mobile ? 28 : 34, marginRight: 4, flexShrink: 0 }} />
        {digits
          ? [...text].map((c, i) => (
              <div key={i} style={{ position: "relative", width: c === "," ? 8 : c === "1" ? (mobile ? 13 : 15) : (mobile ? 16 : 18.6), height: mobile ? 32 : 40, flexShrink: 0 }}>
                <div style={{ ...mask(c === "," ? "coma" : `n${c}`), position: "absolute", left: "50%", top: 0, width: mobile ? 28 : 35.4, height: mobile ? 32 : 40, marginLeft: mobile ? -14 : -17.7 }} />
              </div>
            ))
          : <span style={{ fontFamily: MENU_FONT, fontSize: mobile ? 24 : 32 }}>{text}</span>}
      </div>
      <div style={{ marginTop: 4, fontFamily: MENU_FONT, fontStyle: "italic", fontWeight: 800, fontSize: mobile ? 13 : 16.5, lineHeight: "18px", letterSpacing: -0.4, color: "#000", whiteSpace: "nowrap" }}>{label}</div>
    </motion.div>
  );
}

function MobileMenu({ items, active, onPick }: { items: MenuItem[]; active: number; onPick: (i: number) => void }) {
  const { wallet } = settings.use().data;
  return (
    <div style={{ position: "absolute", inset: 0, zIndex: 20, display: "flex", flexDirection: "column", padding: "max(16px, env(safe-area-inset-top)) 18px max(16px, env(safe-area-inset-bottom)) 18px", pointerEvents: "none" }}>
      <div style={{ display: "flex", justifyContent: "space-between", alignItems: "flex-start", gap: 12 }}>
        <div>
          <div style={{ fontFamily: MENU_FONT, fontWeight: 900, fontStyle: "italic", fontSize: 18, color: "#6af0fa", letterSpacing: 2 }}>TAREAS3R</div>
          <div style={{ fontFamily: MENU_FONT, fontWeight: 900, fontStyle: "italic", fontSize: 54, lineHeight: 0.9, color: "#fff", WebkitTextStroke: "2px #10135a", paintOrder: "stroke fill", transform: "skewX(-8deg)" }}>MAIN</div>
        </div>
        {wallet && <div style={{ marginTop: 6, pointerEvents: "none" }}><Wallet mobile /></div>}
      </div>

      <div style={{ flex: 1, display: "flex", flexDirection: "column", justifyContent: "center", gap: 10, padding: "18px 0" }}>
        {items.map((item, i) => {
          const on = i === active;
          return (
            <motion.button
              key={item.screen}
              initial={{ opacity: 0, x: -30 }}
              animate={{ opacity: 1, x: 0 }}
              transition={{ delay: i * 0.04, duration: 0.25 }}
              onClick={() => onPick(i)}
              style={{
                pointerEvents: "all",
                border: "none",
                background: on ? "rgba(255,255,255,0.96)" : "rgba(10,20,70,0.42)",
                color: on ? "#10135a" : FRONT,
                padding: "14px 18px",
                transform: `skewX(-10deg) translateX(${on ? 10 : 0}px)`,
                boxShadow: on ? `8px 8px 0 ${PINK}` : "0 0 0 1px rgba(106,240,250,0.25)",
                textAlign: "left",
                cursor: "pointer",
              }}
            >
              <div style={{ transform: "skewX(10deg)", display: "flex", alignItems: "center", justifyContent: "space-between", gap: 12 }}>
                <span style={{ fontFamily: MENU_FONT, fontWeight: 900, fontStyle: "italic", fontSize: on ? 34 : 28, letterSpacing: -0.5, lineHeight: 1 }}>{item.label}</span>
                {on && <span style={{ fontFamily: MENU_FONT, fontWeight: 800, fontSize: 13, color: "#2cb9f6" }}>ABRIR</span>}
              </div>
            </motion.button>
          );
        })}
      </div>

      <div style={{ background: "rgba(0,0,0,0.35)", borderLeft: `4px solid ${PINK}`, padding: "12px 14px", pointerEvents: "none" }}>
        <div style={{ fontFamily: MENU_FONT, fontWeight: 800, fontStyle: "italic", fontSize: 20, color: "#fff" }}>{items[active].help}</div>
        <div style={{ fontFamily: MENU_FONT, fontWeight: 700, fontSize: 13, color: "rgba(255,255,255,0.7)", marginTop: 4 }}>Tocá una opción para abrirla</div>
      </div>
    </div>
  );
}

// ── COMPONENT ─────────────────────────────────────────────────────────────────

export default function MainMenu({ items, active, animKey, onHover, onPick }: {
  items: MenuItem[];
  active: number;
  animKey: number;                 // changes every time the selection moves
  onHover: (i: number) => void;
  onPick: (i: number) => void;
}) {
  const mobile = useIsMobile();
  const scale = useStageScale();
  const { wallet } = settings.use().data;
  // Until the selection moves, the cursor plays its opening; afterwards, the bounce
  const [firstKey] = useState(animKey);
  const opening = animKey === firstKey;
  // The words change order in the page when the selection moves, which would restart their entrance
  const [entered, setEntered] = useState(false);
  useEffect(() => {
    const t = setTimeout(() => setEntered(true), (ITEM_FRAMES + items.length * ITEM_INTERVAL) * F * 1000);
    return () => clearTimeout(t);
  }, [items.length]);

  if (mobile) return <MobileMenu items={items} active={active} onPick={onPick} />;

  const slot: { x: number; y: number; white: Tri | number[]; red: Tri | number[] } = SLOTS[items[active].slot];
  const natural = items[active].width * FONT_SIZE;
  const chosen  = Math.min(1, CHOSEN_WIDTH / natural);
  // Cursors were drawn for the game's words: enlarge them to fit a longer label
  const fit = Math.max(1, (natural * chosen * 1.1) / (slot.white[0] - slot.white[4]));
  const points = (t: number[]) => `${t[0] * fit},${t[1] * fit} ${t[2] * fit},${t[3] * fit} ${t[4] * fit},${t[5] * fit}`;

  const at = (s: { x: number; y: number }) => `translate(${ORIGIN.x + s.x} ${ORIGIN.y + s.y})`;
  const cursorIn = (wait: number) =>
    opening ? { animation: `p3r-cursor-in ${CURSOR_FRAMES * F}s ${UP2} ${wait * F}s backwards` } : undefined;

  const text = (i: number, fill: string, size: number) => {
    const s = SLOTS[items[i].slot];
    return (
      <text
        transform={`rotate(${s.angle}) skewX(-4)`}
        textAnchor="middle" y={FONT_SIZE * size * 0.36} rotate={uneven(items[i].label)}
        fontFamily={MENU_FONT} fontSize={FONT_SIZE * size} fontWeight={900} fontStyle="italic" fill={fill}
        style={{ userSelect: "none", letterSpacing: `${SPACING}em`, wordSpacing: "0.12em" }}
      >
        {items[i].label}
      </text>
    );
  };

  const entry = (i: number) => {
    const s = SLOTS[items[i].slot], on = i === active;
    return (
      <g key={items[i].label} transform={at(s)}>
        <g style={entered ? undefined : { animation: `p3r-item ${ITEM_FRAMES * F}s ${UP2} ${i * ITEM_INTERVAL * F}s backwards` }}>
          <g onClick={() => onPick(i)} onMouseMove={e => { if (entered && (e.movementX || e.movementY)) onHover(i); }} style={{ cursor: "pointer", pointerEvents: "all" }}>
            {on
              ? <>{text(i, "#000", chosen)}<g clipPath="url(#p3r-white)">{text(i, "#ff0002", chosen)}</g></>
              : text(i, "back" in s ? BACK : FRONT, s.scale)}
          </g>
        </g>
      </g>
    );
  };

  const order = items.map((_, i) => i);
  const isBack = (i: number) => "back" in SLOTS[items[i].slot];

  return (
    <div className="absolute z-20" style={{ left: "50%", top: "50%", width: 1920, height: 1080, transform: `translate(-50%, -50%) scale(${scale})`, pointerEvents: "none" }}>
      {wallet && <Wallet />}

      <svg viewBox="0 0 1920 1080" width="1920" height="1080" style={{ position: "absolute", inset: 0, overflow: "visible" }}>
        <style>{CURSOR_CSS}</style>
        <clipPath id="p3r-white"><polygon points={points(slot.white)} /></clipPath>

        {order.filter(i => i !== active && isBack(i)).map(entry)}
        {order.filter(i => i !== active && !isBack(i)).map(entry)}

        {/* Cursor: pink triangle (beating) behind the white one */}
        <g key={animKey} transform={at(slot)}>
          <g style={opening ? undefined : { animation: `p3r-bounce ${7 * F}s linear` }}>
            <g style={cursorIn(RED_WAIT)}>
              <polygon
                points={points(slot.red)} fill={PINK}
                style={{ animation: `p3r-pulse ${24 * F}s linear ${opening ? (RED_WAIT + CURSOR_FRAMES) * F : 7 * F}s infinite` }}
              />
            </g>
            <g style={cursorIn(WHITE_WAIT)}>
              <polygon points={points(slot.white)} fill="#fff" />
            </g>
          </g>
        </g>

        {entry(active)}
      </svg>

      <Guide text={items[active].help} keys={[["↵", "Confirmar", () => onPick(active)]]} />
    </div>
  );
}
