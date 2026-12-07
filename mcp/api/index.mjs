// Point d'entrée Vercel : toutes les adresses (/, /mcp/<jeton>) arrivent ici (voir vercel.json).
import { handle } from "../listup-mcp.mjs";
export default function handler(req, res) { return handle(req, res); }
