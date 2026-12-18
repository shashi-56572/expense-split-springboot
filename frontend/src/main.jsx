import React from "react";
import { createRoot } from "react-dom/client";
import App from "./App";
import "./styles.css";

// React 18 ka naya tarika: root banao aur App ko render karo
createRoot(document.getElementById("root")).render(<App />);
