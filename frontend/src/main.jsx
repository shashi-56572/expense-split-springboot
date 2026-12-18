import React from "react";
import { createRoot } from "react-dom/client";
import App from "./App";
import "./styles.css";

// React 18 way: create a root and render App into it
createRoot(document.getElementById("root")).render(<App />);
