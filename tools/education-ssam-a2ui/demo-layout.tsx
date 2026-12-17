import "@copilotkit/react-core/v2/styles.css";
import "@/vendor/transitions/ui-generation.css";
import "./globals.css";
import "@/design-systems/design-systems.css";
import {StaticGenUIProvider} from "@/components/app/static-surface";
import type {ReactNode} from "react";
export const metadata={title:"쌤 · 공식 A2UI 데모"};
export default function RootLayout({children}:{children:ReactNode}){return <html lang="ko" className="font-sans" style={{colorScheme:"light"}}><body><StaticGenUIProvider>{children}</StaticGenUIProvider></body></html>}
