import React from "react";
import { createRoot } from "react-dom/client";
import { AuthApp } from "./AuthApp";
import { Dashboard } from "./Dashboard";
createRoot(document.getElementById("root")!).render(<AuthApp Dashboard={Dashboard} />);
