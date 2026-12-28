# Project Gantt Comparison

Automated schedule comparison generated from the **HoDoWo** GitHub Project.

## Overall Schedule Comparison (By Sprint)

```mermaid
gantt
    title Project Schedule Comparison: Planned vs Actual
    dateFormat  YYYY-MM-DD
    axisFormat  %b %d

    section Sprint 1 - Planned
    App#38 Camera capture with CameraX (Plan) :p_app_38, 2026-10-05, 2026-10-09
    App#47 CI with GitHub Actions (Plan) :p_app_47, 2026-10-06, 2026-10-07
    App#43 Set up LangChain Agent (Plan) :p_app_43, 2026-10-06, 2026-10-08
    App#64 Chat UI (text and images) (Plan) :p_app_64, 2026-10-06, 2026-10-09
    App#41 Vision LLM pipeline detect b (Plan) :p_app_41, 2026-10-06, 2026-10-10
    App#36 Set up SonarQube (Plan) :p_app_36, 2026-10-06, 2026-10-12
    App#46 Repo structure, README and b (Plan) :p_app_46, 2026-10-06, 2026-10-12
    App#49 Walking skeleton Android → F (Plan) :p_app_49, 2026-10-06, 2026-10-12
    App#48 FastAPI on Vercel CORS, rate (Plan) :p_app_48, 2026-10-06, 2026-10-18
    App#61 Button and dial detection (Plan) :p_app_61, 2026-10-06, 2026-10-18
    App#87 Working on fixing issues on (Plan) :p_app_87, 2026-10-06, 2026-10-27
    App#42 Identification result card w (Plan) :p_app_42, 2026-10-07, 2026-10-10
    App#4 Appliance Identification (Plan) :p_app_4, 2026-10-09, 2026-10-21
    App#5 Manual retrieval (Plan) :p_app_5, 2026-10-10, 2026-10-12
    App#53 Firebase project + Auth SDK (Plan) :p_app_53, 2026-10-11, 2026-10-13
    App#54 Login, register and Google s (Plan) :p_app_54, 2026-10-11, 2026-10-17
    App#66 Conversational route history (Plan) :p_app_66, 2026-10-11, 2026-10-19
    App#63 Chat and Q&A (Plan) :p_app_63, 2026-10-11, 2026-10-22
    App#37 Implement Favourites and Rec (Plan) :p_app_37, 2026-10-11, 2026-10-26
    App#55 JWT interceptor + token chec (Plan) :p_app_55, 2026-10-12, 2026-10-13
    App#10 Image Overlay Guide generati (Plan) :p_app_10, 2026-10-12, 2026-10-16
    App#72 Fix SonarQube issues (Plan) :p_app_72, 2026-10-13, 2026-10-14
    App#40 Reinforcement AI learning (Plan) :p_app_40, 2026-10-13, 2026-10-16
    App#39 Upload image to Firebase Sto (Plan) :p_app_39, 2026-10-14, 2026-10-16
    App#65 Error codes (Plan) :p_app_65, 2026-10-14, 2026-10-23
    App#83 Prepare UI to receive SSE (Plan) :p_app_83, 2026-10-15, 2026-10-17
    App#99 Kotlin App Tests (Plan) :p_app_99, 2026-10-15, 2026-10-20
    App#62 Sprint 1 clickable prototype (Plan) :p_app_62, 2026-10-15, 2026-10-29
    App#44 Configure OWASP ZAP (Plan) :p_app_44, 2026-10-17, 2026-10-18
    App#95 Implement bookmark manuals (Plan) :p_app_95, 2026-10-17, 2026-10-18
    App#12 Create Project Documentation (Plan) :p_app_12, 2026-10-20, 2026-10-27
    App#71 Plan Sprint 2 (Plan) :p_app_71, 2026-10-25, 2026-10-28
    section Sprint 1 - Actual
    App#47 CI with GitHub Actions (Actual) :done, a_app_47, 2026-10-06, 2026-10-07
    App#38 Camera capture with CameraX (Actual) :done, a_app_38, 2026-10-06, 2026-10-10
    App#64 Chat UI (text and images) (Actual) :done, a_app_64, 2026-10-07, 2026-10-09
    App#41 Vision LLM pipeline detect b (Actual) :done, a_app_41, 2026-10-07, 2026-10-10
    App#43 Set up LangChain Agent (Actual) :done, a_app_43, 2026-10-08, 2026-10-10
    App#4 Appliance Identification (Actual) :done, a_app_4, 2026-10-09, 2026-10-20
    App#42 Identification result card w (Actual) :done, a_app_42, 2026-10-10, 2026-10-11
    App#5 Manual retrieval (Actual) :done, a_app_5, 2026-10-10, 2026-10-12
    App#36 Set up SonarQube (Actual) :done, a_app_36, 2026-10-11, 2026-10-12
    App#46 Repo structure, README and b (Actual) :done, a_app_46, 2026-10-11, 2026-10-12
    App#49 Walking skeleton Android → F (Actual) :done, a_app_49, 2026-10-11, 2026-10-12
    App#87 Working on fixing issues on (Actual) :done, a_app_87, 2026-10-11, 2026-10-20
    App#54 Login, register and Google s (Actual) :done, a_app_54, 2026-10-11, 2026-10-21
    App#37 Implement Favourites and Rec (Actual) :done, a_app_37, 2026-10-11, 2026-10-26
    App#55 JWT interceptor + token chec (Actual) :done, a_app_55, 2026-10-12, 2026-10-13
    App#63 Chat and Q&A (Actual) :done, a_app_63, 2026-10-12, 2026-10-20
    App#53 Firebase project + Auth SDK (Actual) :done, a_app_53, 2026-10-13, 2026-10-14
    App#72 Fix SonarQube issues (Actual) :done, a_app_72, 2026-10-13, 2026-10-14
    App#66 Conversational route history (Actual) :done, a_app_66, 2026-10-13, 2026-10-17
    App#99 Kotlin App Tests (Actual) :done, a_app_99, 2026-10-13, 2026-10-21
    App#48 FastAPI on Vercel CORS, rate (Actual) :done, a_app_48, 2026-10-15, 2026-10-16
    App#61 Button and dial detection (Actual) :done, a_app_61, 2026-10-15, 2026-10-16
    App#83 Prepare UI to receive SSE (Actual) :done, a_app_83, 2026-10-15, 2026-10-16
    App#10 Image Overlay Guide generati (Actual) :done, a_app_10, 2026-10-15, 2026-10-17
    App#44 Configure OWASP ZAP (Actual) :done, a_app_44, 2026-10-16, 2026-10-17
    App#62 Sprint 1 clickable prototype (Actual) :done, a_app_62, 2026-10-16, 2026-10-17
    App#92 Interactive control panel ov (Actual) :done, a_app_92, 2026-10-16, 2026-10-17
    App#95 Implement bookmark manuals (Actual) :done, a_app_95, 2026-10-17, 2026-10-18
    App#39 Upload image to Firebase Sto (Actual) :done, a_app_39, 2026-10-18, 2026-10-20
    App#40 Reinforcement AI learning (Actual) :done, a_app_40, 2026-10-18, 2026-10-20
    App#65 Error codes (Actual) :done, a_app_65, 2026-10-18, 2026-10-21
    App#71 Plan Sprint 2 (Actual) :done, a_app_71, 2026-10-25, 2026-10-26

    section Sprint 2 - Planned
    Backend#31 Marketplace Firestore sc (Plan) :p_backend_31, 2026-10-28, 2026-10-30
    App#122 Mockups marketplace, ads an (Plan) :p_app_122, 2026-10-28, 2026-10-31
    Backend#25 Marketplace data model a (Plan) :p_backend_25, 2026-10-28, 2026-11-03
    Backend#32 Security rules for marke (Plan) :p_backend_32, 2026-10-30, 2026-11-01
    Backend#33 Curated CSV seed partner (Plan) :p_backend_33, 2026-10-30, 2026-11-02
    App#138 Marketplace tab and entry p (Plan) :p_app_138, 2026-10-31, 2026-11-03
    App#111 Marketplace app screens (Plan) :p_app_111, 2026-10-31, 2026-11-27
    Backend#45 Marketplace end-to-end t (Plan) :p_backend_45, 2026-11-01, 2026-11-22
    Backend#34 Composite indexes for se (Plan) :p_backend_34, 2026-11-02, 2026-11-03
    Backend#27 Second-hand listings API (Plan) :p_backend_27, 2026-11-02, 2026-11-07
    Backend#37 Spare parts search and f (Plan) :p_backend_37, 2026-11-03, 2026-11-06
    App#143 Payment section (Stripe tes (Plan) :p_app_143, 2026-11-03, 2026-11-10
    Backend#26 Marketplace catalogue an (Plan) :p_backend_26, 2026-11-03, 2026-11-13
    App#144 Order confirmation and purc (Plan) :p_app_144, 2026-11-03, 2026-11-24
    Backend#39 Official partner product (Plan) :p_backend_39, 2026-11-04, 2026-11-07
    Backend#36 Listing image upload and (Plan) :p_backend_36, 2026-11-05, 2026-11-07
    Backend#38 Part detail and compatib (Plan) :p_backend_38, 2026-11-06, 2026-11-08
    App#145 Post-to-sell form (photos, (Plan) :p_app_145, 2026-11-07, 2026-11-12
    Backend#30 Diagnosis to suggested s (Plan) :p_backend_30, 2026-11-08, 2026-11-12
    App#148 Parts catalogue UI (list, f (Plan) :p_app_148, 2026-11-09, 2026-11-13
    Backend#40 Unified product search n (Plan) :p_backend_40, 2026-11-09, 2026-11-13
    Backend#44 Forum API categories, th (Plan) :p_backend_44, 2026-11-09, 2026-11-13
    App#108 Parts catalogue and diagnos (Plan) :p_app_108, 2026-11-09, 2026-11-16
    App#17 Forum about concrete home ap (Plan) :p_app_17, 2026-11-09, 2026-11-20
    Backend#24 Partner catalogue import (Plan) :p_backend_24, 2026-11-10, 2026-11-11
    Backend#42 Cart API (Plan) :p_backend_42, 2026-11-10, 2026-11-12
    Backend#28 Cart, checkout and purch (Plan) :p_backend_28, 2026-11-10, 2026-11-19
    App#146 My listings edit, mark as s (Plan) :p_app_146, 2026-11-12, 2026-11-14
    App#142 Cart page and cart state (Plan) :p_app_142, 2026-11-12, 2026-11-16
    App#149 Error resolution card sugge (Plan) :p_app_149, 2026-11-13, 2026-11-16
    Backend#41 Partner tiers, sponsored (Plan) :p_backend_41, 2026-11-13, 2026-11-17
    App#139 Product search page with ne (Plan) :p_app_139, 2026-11-13, 2026-11-18
    Backend#43 Stripe test-mode checkou (Plan) :p_backend_43, 2026-11-13, 2026-11-19
    Backend#29 Search ranking partner s (Plan) :p_backend_29, 2026-11-13, 2026-11-20
    Backend#35 Second-hand listing CRUD (Plan) :p_backend_35, 2026-11-16, 2026-11-17
    App#140 Product detail page (new, s (Plan) :p_app_140, 2026-11-16, 2026-11-19
    App#150 Forum UI categories, thread (Plan) :p_app_150, 2026-11-16, 2026-11-20
    App#141 Ads / sponsored partners pa (Plan) :p_app_141, 2026-11-18, 2026-11-20
    App#13 Sprint 2 documentation and p (Plan) :p_app_13, 2026-11-22, 2026-11-23
    section Sprint 2 - Actual
    App#111 Marketplace app screens (Actual) :done, a_app_111, 2026-10-29, 2026-11-20
    Backend#31 Marketplace Firestore sc (Actual) :done, a_backend_31, 2026-10-30, 2026-11-02
    Backend#24 Partner catalogue import (Actual) :done, a_backend_24, 2026-10-31, 2026-11-10
    App#122 Mockups marketplace, ads an (Actual) :done, a_app_122, 2026-11-01, 2026-11-05
    App#140 Product detail page (new, s (Actual) :done, a_app_140, 2026-11-02, 2026-11-03
    Backend#32 Security rules for marke (Actual) :done, a_backend_32, 2026-11-02, 2026-11-04
    Backend#39 Official partner product (Actual) :done, a_backend_39, 2026-11-02, 2026-11-05
    Backend#26 Marketplace catalogue an (Actual) :done, a_backend_26, 2026-11-02, 2026-11-11
    Backend#45 Marketplace end-to-end t (Actual) :done, a_backend_45, 2026-11-02, 2026-11-19
    App#143 Payment section (Stripe tes (Actual) :done, a_app_143, 2026-11-03, 2026-11-06
    App#108 Parts catalogue and diagnos (Actual) :done, a_app_108, 2026-11-03, 2026-11-09
    App#146 My listings edit, mark as s (Actual) :done, a_app_146, 2026-11-04, 2026-11-05
    Backend#33 Curated CSV seed partner (Actual) :done, a_backend_33, 2026-11-04, 2026-11-08
    Backend#28 Cart, checkout and purch (Actual) :done, a_backend_28, 2026-11-06, 2026-11-08
    Backend#43 Stripe test-mode checkou (Actual) :done, a_backend_43, 2026-11-06, 2026-11-10
    App#138 Marketplace tab and entry p (Actual) :done, a_app_138, 2026-11-06, 2026-11-11
    Backend#27 Second-hand listings API (Actual) :done, a_backend_27, 2026-11-06, 2026-11-11
    Backend#40 Unified product search n (Actual) :done, a_backend_40, 2026-11-06, 2026-11-11
    App#139 Product search page with ne (Actual) :done, a_app_139, 2026-11-06, 2026-11-18
    App#145 Post-to-sell form (photos, (Actual) :done, a_app_145, 2026-11-08, 2026-11-09
    App#148 Parts catalogue UI (list, f (Actual) :done, a_app_148, 2026-11-09, 2026-11-10
    Backend#25 Marketplace data model a (Actual) :done, a_backend_25, 2026-11-09, 2026-11-12
    App#141 Ads / sponsored partners pa (Actual) :done, a_app_141, 2026-11-10, 2026-11-11
    App#149 Error resolution card sugge (Actual) :done, a_app_149, 2026-11-10, 2026-11-11
    Backend#34 Composite indexes for se (Actual) :done, a_backend_34, 2026-11-10, 2026-11-13
    Backend#38 Part detail and compatib (Actual) :done, a_backend_38, 2026-11-10, 2026-11-14
    Backend#35 Second-hand listing CRUD (Actual) :done, a_backend_35, 2026-11-10, 2026-11-16
    Backend#44 Forum API categories, th (Actual) :done, a_backend_44, 2026-11-10, 2026-11-22
    Backend#42 Cart API (Actual) :done, a_backend_42, 2026-11-11, 2026-11-14
    Backend#29 Search ranking partner s (Actual) :done, a_backend_29, 2026-11-11, 2026-11-16
    Backend#37 Spare parts search and f (Actual) :done, a_backend_37, 2026-11-11, 2026-11-17
    App#17 Forum about concrete home ap (Actual) :done, a_app_17, 2026-11-12, 2026-11-16
    App#150 Forum UI categories, thread (Actual) :done, a_app_150, 2026-11-13, 2026-11-20
    App#142 Cart page and cart state (Actual) :done, a_app_142, 2026-11-14, 2026-11-15
    Backend#30 Diagnosis to suggested s (Actual) :done, a_backend_30, 2026-11-15, 2026-11-17
    Backend#36 Listing image upload and (Actual) :done, a_backend_36, 2026-11-16, 2026-11-17
    App#13 Sprint 2 documentation and p (Actual) :done, a_app_13, 2026-11-17, 2026-11-22
    App#144 Order confirmation and purc (Actual) :done, a_app_144, 2026-11-18, 2026-11-20
    Backend#41 Partner tiers, sponsored (Actual) :done, a_backend_41, 2026-11-18, 2026-11-21

    section Sprint 3 - Planned
    App#211 Persist appearance and acce (Plan) :p_app_211, 2026-11-25, 2026-11-26
    App#7 Bootstrap Web repository init (Plan) :p_app_7, 2026-11-25, 2026-11-26
    App#170 User-adjustable font size s (Plan) :p_app_170, 2026-11-25, 2026-11-27
    App#226 TalkBack audit meaningful c (Plan) :p_app_226, 2026-11-25, 2026-11-27
    App#230 Extract strings Auth, Profi (Plan) :p_app_230, 2026-11-25, 2026-11-27
    App#231 Extract strings Home, Chat, (Plan) :p_app_231, 2026-11-25, 2026-11-28
    App#18 ARcore implementation (Plan) :p_app_18, 2026-11-25, 2026-12-14
    App#214 Complete the dark palette a (Plan) :p_app_214, 2026-11-26, 2026-11-30
    App#210 Settings hub appearance, ac (Plan) :p_app_210, 2026-11-27, 2026-11-30
    App#232 Extract strings Market, Pro (Plan) :p_app_232, 2026-11-27, 2026-12-01
    App#2 Landing page design system re (Plan) :p_app_2, 2026-11-27, 2026-12-02
    App#227 Touch targets, focus order (Plan) :p_app_227, 2026-11-30, 2026-12-01
    App#239 ARCore SDK, capability chec (Plan) :p_app_239, 2026-11-30, 2026-12-02
    App#168 Dark mode (follow system + (Plan) :p_app_168, 2026-11-30, 2026-12-03
    App#19 Speech To Text (Plan) :p_app_19, 2026-12-01, 2026-12-02
    App#212 Apply theme, font scale and (Plan) :p_app_212, 2026-12-01, 2026-12-02
    App#219 Colour-vision filter engine (Plan) :p_app_219, 2026-12-01, 2026-12-03
    App#276 Upgrade Espresso and androi (Plan) :p_app_276, 2026-12-02, 2026-12-03
    App#1 Landing page app announcement (Plan) :p_app_1, 2026-12-02, 2026-12-04
    App#213 High-contrast appearance op (Plan) :p_app_213, 2026-12-02, 2026-12-04
    App#233 Spanish translation (values (Plan) :p_app_233, 2026-12-02, 2026-12-04
    Backend#94 Partner accounts API pro (Plan) :p_backend_94, 2026-12-02, 2026-12-04
    App#216 Font size control slider, p (Plan) :p_app_216, 2026-12-03, 2026-12-04
    App#215 Dark mode visual QA across (Plan) :p_app_215, 2026-12-03, 2026-12-07
    App#228 WCAG AA contrast audit acro (Plan) :p_app_228, 2026-12-03, 2026-12-07
    App#234 Catalan translation (values (Plan) :p_app_234, 2026-12-03, 2026-12-07
    App#240 AR session lifecycle, camer (Plan) :p_app_240, 2026-12-03, 2026-12-08
    App#220 Protanopia (red/green) colo (Plan) :p_app_220, 2026-12-04, 2026-12-05
    Backend#95 Audit log for partner an (Plan) :p_backend_95, 2026-12-04, 2026-12-05
    App#3 Landing page i18n (EN/ES/CA), (Plan) :p_app_3, 2026-12-04, 2026-12-08
    App#169 Multi-language support (i18 (Plan) :p_app_169, 2026-12-04, 2026-12-11
    App#16 Off-peak electricity tips (Plan) :p_app_16, 2026-12-05, 2026-12-08
    App#217 Font scaling audit and fixe (Plan) :p_app_217, 2026-12-07, 2026-12-08
    App#221 Deuteranopia (green/red) co (Plan) :p_app_221, 2026-12-07, 2026-12-08
    App#222 Tritanopia (blue/yellow) co (Plan) :p_app_222, 2026-12-07, 2026-12-08
    App#235 In-app language selector wi (Plan) :p_app_235, 2026-12-07, 2026-12-09
    Backend#96 Sponsored campaigns API (Plan) :p_backend_96, 2026-12-07, 2026-12-09
    App#4 Partner portal authentication (Plan) :p_app_4, 2026-12-07, 2026-12-10
    App#223 Grayscale mode (Plan) :p_app_223, 2026-12-08, 2026-12-09
    App#224 Colour tint mode with selec (Plan) :p_app_224, 2026-12-08, 2026-12-09
    App#229 Never rely on colour alone (Plan) :p_app_229, 2026-12-08, 2026-12-09
    App#236 Locale-aware formatting for (Plan) :p_app_236, 2026-12-09, 2026-12-10
    Backend#97 Sponsored performance st (Plan) :p_backend_97, 2026-12-09, 2026-12-11
    App#241 AR guide overlay, step navi (Plan) :p_app_241, 2026-12-09, 2026-12-16
    App#225 Colour-vision preview scree (Plan) :p_app_225, 2026-12-10, 2026-12-11
    App#237 Propagate the selected lang (Plan) :p_app_237, 2026-12-10, 2026-12-14
    App#5 Partner dashboard company pro (Plan) :p_app_5, 2026-12-10, 2026-12-16
    App#275 Sponsored product impressio (Plan) :p_app_275, 2026-12-11, 2026-12-12
    App#218 Font scaling audit and fixe (Plan) :p_app_218, 2026-12-14, 2026-12-15
    App#22 Appliance efficiency and con (Plan) :p_app_22, 2026-12-14, 2026-12-16
    App#238 Pseudolocale and RTL valida (Plan) :p_app_238, 2026-12-14, 2026-12-16
    App#6 Web CI/CD Vercel deployment, (Plan) :p_app_6, 2026-12-14, 2026-12-18
    App#277 OWASP ZAP security scan of (Plan) :p_app_277, 2026-12-16, 2026-12-18
    App#20 Support us / donations (Plan) :p_app_20, 2026-12-17, 2026-12-19
    App#14 Create Project Documentation (Plan) :p_app_14, 2026-12-18, 2026-12-19
    section Sprint 3 - Actual
    App#211 Persist appearance and acce (Actual) :done, a_app_211, 2026-11-25, 2026-11-27
    App#18 ARcore implementation (Actual) :done, a_app_18, 2026-11-25, 2026-12-09
    App#231 Extract strings Home, Chat, (Actual) :done, a_app_231, 2026-11-26, 2026-11-27
    App#214 Complete the dark palette a (Actual) :done, a_app_214, 2026-11-26, 2026-12-30
    App#19 Speech To Text (Actual) :done, a_app_19, 2026-11-27, 2026-11-29
    App#7 Bootstrap Web repository init (Actual) :done, a_app_7, 2026-11-27, 2026-11-29
    App#210 Settings hub appearance, ac (Actual) :done, a_app_210, 2026-11-27, 2026-12-01
    App#232 Extract strings Market, Pro (Actual) :done, a_app_232, 2026-11-29, 2026-12-01
    App#230 Extract strings Auth, Profi (Actual) :done, a_app_230, 2026-11-30, 2026-12-02
    App#212 Apply theme, font scale and (Actual) :done, a_app_212, 2026-12-01, 2026-12-02
    App#219 Colour-vision filter engine (Actual) :done, a_app_219, 2026-12-01, 2026-12-02
    App#220 Protanopia (red/green) colo (Actual) :done, a_app_220, 2026-12-01, 2026-12-02
    App#239 ARCore SDK, capability chec (Actual) :done, a_app_239, 2026-12-01, 2026-12-03
    App#234 Catalan translation (values (Actual) :done, a_app_234, 2026-12-01, 2026-12-04
    Backend#94 Partner accounts API pro (Actual) :done, a_backend_94, 2026-12-01, 2026-12-04
    App#168 Dark mode (follow system + (Actual) :done, a_app_168, 2026-12-02, 2026-12-04
    App#213 High-contrast appearance op (Actual) :done, a_app_213, 2026-12-02, 2026-12-04
    App#216 Font size control slider, p (Actual) :done, a_app_216, 2026-12-03, 2026-12-04
    App#221 Deuteranopia (green/red) co (Actual) :done, a_app_221, 2026-12-03, 2026-12-04
    App#276 Upgrade Espresso and androi (Actual) :done, a_app_276, 2026-12-03, 2026-12-04
    App#16 Off-peak electricity tips (Actual) :done, a_app_16, 2026-12-04, 2026-12-08
    App#240 AR session lifecycle, camer (Actual) :done, a_app_240, 2026-12-04, 2026-12-10
    App#169 Multi-language support (i18 (Actual) :done, a_app_169, 2026-12-04, 2026-12-11
    App#233 Spanish translation (values (Actual) :done, a_app_233, 2026-12-05, 2026-12-07
    App#235 In-app language selector wi (Actual) :done, a_app_235, 2026-12-06, 2026-12-08
    App#5 Partner dashboard company pro (Actual) :done, a_app_5, 2026-12-06, 2026-12-15
    App#217 Font scaling audit and fixe (Actual) :done, a_app_217, 2026-12-08, 2026-12-09
    App#3 Landing page i18n (EN/ES/CA), (Actual) :done, a_app_3, 2026-12-08, 2026-12-10
    Backend#96 Sponsored campaigns API (Actual) :done, a_backend_96, 2026-12-08, 2026-12-10
    Backend#97 Sponsored performance st (Actual) :done, a_backend_97, 2026-12-08, 2026-12-10
    App#4 Partner portal authentication (Actual) :done, a_app_4, 2026-12-08, 2026-12-13
    App#6 Web CI/CD Vercel deployment, (Actual) :done, a_app_6, 2026-12-08, 2026-12-13
    App#1 Landing page app announcement (Actual) :done, a_app_1, 2026-12-09, 2026-12-10
    App#215 Dark mode visual QA across (Actual) :done, a_app_215, 2026-12-09, 2026-12-11
    App#2 Landing page design system re (Actual) :done, a_app_2, 2026-12-09, 2026-12-13
    App#237 Propagate the selected lang (Actual) :done, a_app_237, 2026-12-09, 2026-12-13
    App#241 AR guide overlay, step navi (Actual) :done, a_app_241, 2026-12-09, 2026-12-14
    App#236 Locale-aware formatting for (Actual) :done, a_app_236, 2026-12-10, 2026-12-11
    Backend#95 Audit log for partner an (Actual) :done, a_backend_95, 2026-12-10, 2026-12-12
    App#170 User-adjustable font size s (Actual) :done, a_app_170, 2026-12-10, 2026-12-15
    App#275 Sponsored product impressio (Actual) :done, a_app_275, 2026-12-11, 2026-12-12
    App#218 Font scaling audit and fixe (Actual) :done, a_app_218, 2026-12-13, 2026-12-15
    App#226 TalkBack audit meaningful c (Actual) :done, a_app_226, 2026-12-14, 2026-12-15
    App#22 Appliance efficiency and con (Actual) :done, a_app_22, 2026-12-14, 2026-12-17
    App#222 Tritanopia (blue/yellow) co (Actual) :done, a_app_222, 2026-12-15, 2026-12-16
    App#223 Grayscale mode (Actual) :done, a_app_223, 2026-12-15, 2026-12-16
    App#224 Colour tint mode with selec (Actual) :done, a_app_224, 2026-12-15, 2026-12-16
    App#229 Never rely on colour alone (Actual) :done, a_app_229, 2026-12-15, 2026-12-16
    App#238 Pseudolocale and RTL valida (Actual) :done, a_app_238, 2026-12-15, 2026-12-17
    App#225 Colour-vision preview scree (Actual) :done, a_app_225, 2026-12-16, 2026-12-17
    App#227 Touch targets, focus order (Actual) :done, a_app_227, 2026-12-16, 2026-12-17
    App#228 WCAG AA contrast audit acro (Actual) :done, a_app_228, 2026-12-16, 2026-12-17
    App#277 OWASP ZAP security scan of (Actual) :done, a_app_277, 2026-12-16, 2026-12-18
    App#14 Create Project Documentation (Actual) :done, a_app_14, 2026-12-17, 2026-12-19
    App#20 Support us / donations (Actual) :done, a_app_20, 2026-12-17, 2026-12-21

    section Backlog - Planned
    App#50 Contextual prompt synthesize (Plan) :p_app_50, 2026-10-10, 2026-10-11
    App#52 Manual reader UI (Plan) :p_app_52, 2026-10-12, 2026-10-14
    App#57 Guide step image display UI (Plan) :p_app_57, 2026-10-12, 2026-10-20
    section Backlog - Actual
    App#57 Guide step image display UI (Actual) :done, a_app_57, 2026-10-16, 2026-10-20

```

## Sprint 1 Detail (Planned vs Actual)

```mermaid
gantt
    title Sprint 1 Schedule: Planned vs Actual
    dateFormat  YYYY-MM-DD
    axisFormat  %d/%m

    section Planned (Baseline)
    App#38 Camera capture with CameraX (Plan) :p_app_38, 2026-10-05, 2026-10-09
    App#47 CI with GitHub Actions (Plan) :p_app_47, 2026-10-06, 2026-10-07
    App#43 Set up LangChain Agent (Plan) :p_app_43, 2026-10-06, 2026-10-08
    App#64 Chat UI (text and images) (Plan) :p_app_64, 2026-10-06, 2026-10-09
    App#41 Vision LLM pipeline detect b (Plan) :p_app_41, 2026-10-06, 2026-10-10
    App#36 Set up SonarQube (Plan) :p_app_36, 2026-10-06, 2026-10-12
    App#46 Repo structure, README and b (Plan) :p_app_46, 2026-10-06, 2026-10-12
    App#49 Walking skeleton Android → F (Plan) :p_app_49, 2026-10-06, 2026-10-12
    App#48 FastAPI on Vercel CORS, rate (Plan) :p_app_48, 2026-10-06, 2026-10-18
    App#61 Button and dial detection (Plan) :p_app_61, 2026-10-06, 2026-10-18
    App#87 Working on fixing issues on (Plan) :p_app_87, 2026-10-06, 2026-10-27
    App#42 Identification result card w (Plan) :p_app_42, 2026-10-07, 2026-10-10
    App#4 Appliance Identification (Plan) :p_app_4, 2026-10-09, 2026-10-21
    App#5 Manual retrieval (Plan) :p_app_5, 2026-10-10, 2026-10-12
    App#53 Firebase project + Auth SDK (Plan) :p_app_53, 2026-10-11, 2026-10-13
    App#54 Login, register and Google s (Plan) :p_app_54, 2026-10-11, 2026-10-17
    App#66 Conversational route history (Plan) :p_app_66, 2026-10-11, 2026-10-19
    App#63 Chat and Q&A (Plan) :p_app_63, 2026-10-11, 2026-10-22
    App#37 Implement Favourites and Rec (Plan) :p_app_37, 2026-10-11, 2026-10-26
    App#55 JWT interceptor + token chec (Plan) :p_app_55, 2026-10-12, 2026-10-13
    App#10 Image Overlay Guide generati (Plan) :p_app_10, 2026-10-12, 2026-10-16
    App#72 Fix SonarQube issues (Plan) :p_app_72, 2026-10-13, 2026-10-14
    App#40 Reinforcement AI learning (Plan) :p_app_40, 2026-10-13, 2026-10-16
    App#39 Upload image to Firebase Sto (Plan) :p_app_39, 2026-10-14, 2026-10-16
    App#65 Error codes (Plan) :p_app_65, 2026-10-14, 2026-10-23
    App#83 Prepare UI to receive SSE (Plan) :p_app_83, 2026-10-15, 2026-10-17
    App#99 Kotlin App Tests (Plan) :p_app_99, 2026-10-15, 2026-10-20
    App#62 Sprint 1 clickable prototype (Plan) :p_app_62, 2026-10-15, 2026-10-29
    App#44 Configure OWASP ZAP (Plan) :p_app_44, 2026-10-17, 2026-10-18
    App#95 Implement bookmark manuals (Plan) :p_app_95, 2026-10-17, 2026-10-18
    App#12 Create Project Documentation (Plan) :p_app_12, 2026-10-20, 2026-10-27
    App#71 Plan Sprint 2 (Plan) :p_app_71, 2026-10-25, 2026-10-28

    section Actual Execution
    App#47 CI with GitHub Actions (Actual) :done, a_app_47, 2026-10-06, 2026-10-07
    App#38 Camera capture with CameraX (Actual) :done, a_app_38, 2026-10-06, 2026-10-10
    App#64 Chat UI (text and images) (Actual) :done, a_app_64, 2026-10-07, 2026-10-09
    App#41 Vision LLM pipeline detect b (Actual) :done, a_app_41, 2026-10-07, 2026-10-10
    App#43 Set up LangChain Agent (Actual) :done, a_app_43, 2026-10-08, 2026-10-10
    App#4 Appliance Identification (Actual) :done, a_app_4, 2026-10-09, 2026-10-20
    App#42 Identification result card w (Actual) :done, a_app_42, 2026-10-10, 2026-10-11
    App#5 Manual retrieval (Actual) :done, a_app_5, 2026-10-10, 2026-10-12
    App#36 Set up SonarQube (Actual) :done, a_app_36, 2026-10-11, 2026-10-12
    App#46 Repo structure, README and b (Actual) :done, a_app_46, 2026-10-11, 2026-10-12
    App#49 Walking skeleton Android → F (Actual) :done, a_app_49, 2026-10-11, 2026-10-12
    App#87 Working on fixing issues on (Actual) :done, a_app_87, 2026-10-11, 2026-10-20
    App#54 Login, register and Google s (Actual) :done, a_app_54, 2026-10-11, 2026-10-21
    App#37 Implement Favourites and Rec (Actual) :done, a_app_37, 2026-10-11, 2026-10-26
    App#55 JWT interceptor + token chec (Actual) :done, a_app_55, 2026-10-12, 2026-10-13
    App#63 Chat and Q&A (Actual) :done, a_app_63, 2026-10-12, 2026-10-20
    App#53 Firebase project + Auth SDK (Actual) :done, a_app_53, 2026-10-13, 2026-10-14
    App#72 Fix SonarQube issues (Actual) :done, a_app_72, 2026-10-13, 2026-10-14
    App#66 Conversational route history (Actual) :done, a_app_66, 2026-10-13, 2026-10-17
    App#99 Kotlin App Tests (Actual) :done, a_app_99, 2026-10-13, 2026-10-21
    App#48 FastAPI on Vercel CORS, rate (Actual) :done, a_app_48, 2026-10-15, 2026-10-16
    App#61 Button and dial detection (Actual) :done, a_app_61, 2026-10-15, 2026-10-16
    App#83 Prepare UI to receive SSE (Actual) :done, a_app_83, 2026-10-15, 2026-10-16
    App#10 Image Overlay Guide generati (Actual) :done, a_app_10, 2026-10-15, 2026-10-17
    App#44 Configure OWASP ZAP (Actual) :done, a_app_44, 2026-10-16, 2026-10-17
    App#62 Sprint 1 clickable prototype (Actual) :done, a_app_62, 2026-10-16, 2026-10-17
    App#92 Interactive control panel ov (Actual) :done, a_app_92, 2026-10-16, 2026-10-17
    App#95 Implement bookmark manuals (Actual) :done, a_app_95, 2026-10-17, 2026-10-18
    App#39 Upload image to Firebase Sto (Actual) :done, a_app_39, 2026-10-18, 2026-10-20
    App#40 Reinforcement AI learning (Actual) :done, a_app_40, 2026-10-18, 2026-10-20
    App#65 Error codes (Actual) :done, a_app_65, 2026-10-18, 2026-10-21
    App#71 Plan Sprint 2 (Actual) :done, a_app_71, 2026-10-25, 2026-10-26
```

## Sprint 2 Detail (Planned vs Actual)

```mermaid
gantt
    title Sprint 2 Schedule: Planned vs Actual
    dateFormat  YYYY-MM-DD
    axisFormat  %d/%m

    section Planned (Baseline)
    Backend#31 Marketplace Firestore sc (Plan) :p_backend_31, 2026-10-28, 2026-10-30
    App#122 Mockups marketplace, ads an (Plan) :p_app_122, 2026-10-28, 2026-10-31
    Backend#25 Marketplace data model a (Plan) :p_backend_25, 2026-10-28, 2026-11-03
    Backend#32 Security rules for marke (Plan) :p_backend_32, 2026-10-30, 2026-11-01
    Backend#33 Curated CSV seed partner (Plan) :p_backend_33, 2026-10-30, 2026-11-02
    App#138 Marketplace tab and entry p (Plan) :p_app_138, 2026-10-31, 2026-11-03
    App#111 Marketplace app screens (Plan) :p_app_111, 2026-10-31, 2026-11-27
    Backend#45 Marketplace end-to-end t (Plan) :p_backend_45, 2026-11-01, 2026-11-22
    Backend#34 Composite indexes for se (Plan) :p_backend_34, 2026-11-02, 2026-11-03
    Backend#27 Second-hand listings API (Plan) :p_backend_27, 2026-11-02, 2026-11-07
    Backend#37 Spare parts search and f (Plan) :p_backend_37, 2026-11-03, 2026-11-06
    App#143 Payment section (Stripe tes (Plan) :p_app_143, 2026-11-03, 2026-11-10
    Backend#26 Marketplace catalogue an (Plan) :p_backend_26, 2026-11-03, 2026-11-13
    App#144 Order confirmation and purc (Plan) :p_app_144, 2026-11-03, 2026-11-24
    Backend#39 Official partner product (Plan) :p_backend_39, 2026-11-04, 2026-11-07
    Backend#36 Listing image upload and (Plan) :p_backend_36, 2026-11-05, 2026-11-07
    Backend#38 Part detail and compatib (Plan) :p_backend_38, 2026-11-06, 2026-11-08
    App#145 Post-to-sell form (photos, (Plan) :p_app_145, 2026-11-07, 2026-11-12
    Backend#30 Diagnosis to suggested s (Plan) :p_backend_30, 2026-11-08, 2026-11-12
    App#148 Parts catalogue UI (list, f (Plan) :p_app_148, 2026-11-09, 2026-11-13
    Backend#40 Unified product search n (Plan) :p_backend_40, 2026-11-09, 2026-11-13
    Backend#44 Forum API categories, th (Plan) :p_backend_44, 2026-11-09, 2026-11-13
    App#108 Parts catalogue and diagnos (Plan) :p_app_108, 2026-11-09, 2026-11-16
    App#17 Forum about concrete home ap (Plan) :p_app_17, 2026-11-09, 2026-11-20
    Backend#24 Partner catalogue import (Plan) :p_backend_24, 2026-11-10, 2026-11-11
    Backend#42 Cart API (Plan) :p_backend_42, 2026-11-10, 2026-11-12
    Backend#28 Cart, checkout and purch (Plan) :p_backend_28, 2026-11-10, 2026-11-19
    App#146 My listings edit, mark as s (Plan) :p_app_146, 2026-11-12, 2026-11-14
    App#142 Cart page and cart state (Plan) :p_app_142, 2026-11-12, 2026-11-16
    App#149 Error resolution card sugge (Plan) :p_app_149, 2026-11-13, 2026-11-16
    Backend#41 Partner tiers, sponsored (Plan) :p_backend_41, 2026-11-13, 2026-11-17
    App#139 Product search page with ne (Plan) :p_app_139, 2026-11-13, 2026-11-18
    Backend#43 Stripe test-mode checkou (Plan) :p_backend_43, 2026-11-13, 2026-11-19
    Backend#29 Search ranking partner s (Plan) :p_backend_29, 2026-11-13, 2026-11-20
    Backend#35 Second-hand listing CRUD (Plan) :p_backend_35, 2026-11-16, 2026-11-17
    App#140 Product detail page (new, s (Plan) :p_app_140, 2026-11-16, 2026-11-19
    App#150 Forum UI categories, thread (Plan) :p_app_150, 2026-11-16, 2026-11-20
    App#141 Ads / sponsored partners pa (Plan) :p_app_141, 2026-11-18, 2026-11-20
    App#13 Sprint 2 documentation and p (Plan) :p_app_13, 2026-11-22, 2026-11-23

    section Actual Execution
    App#111 Marketplace app screens (Actual) :done, a_app_111, 2026-10-29, 2026-11-20
    Backend#31 Marketplace Firestore sc (Actual) :done, a_backend_31, 2026-10-30, 2026-11-02
    Backend#24 Partner catalogue import (Actual) :done, a_backend_24, 2026-10-31, 2026-11-10
    App#122 Mockups marketplace, ads an (Actual) :done, a_app_122, 2026-11-01, 2026-11-05
    App#140 Product detail page (new, s (Actual) :done, a_app_140, 2026-11-02, 2026-11-03
    Backend#32 Security rules for marke (Actual) :done, a_backend_32, 2026-11-02, 2026-11-04
    Backend#39 Official partner product (Actual) :done, a_backend_39, 2026-11-02, 2026-11-05
    Backend#26 Marketplace catalogue an (Actual) :done, a_backend_26, 2026-11-02, 2026-11-11
    Backend#45 Marketplace end-to-end t (Actual) :done, a_backend_45, 2026-11-02, 2026-11-19
    App#143 Payment section (Stripe tes (Actual) :done, a_app_143, 2026-11-03, 2026-11-06
    App#108 Parts catalogue and diagnos (Actual) :done, a_app_108, 2026-11-03, 2026-11-09
    App#146 My listings edit, mark as s (Actual) :done, a_app_146, 2026-11-04, 2026-11-05
    Backend#33 Curated CSV seed partner (Actual) :done, a_backend_33, 2026-11-04, 2026-11-08
    Backend#28 Cart, checkout and purch (Actual) :done, a_backend_28, 2026-11-06, 2026-11-08
    Backend#43 Stripe test-mode checkou (Actual) :done, a_backend_43, 2026-11-06, 2026-11-10
    App#138 Marketplace tab and entry p (Actual) :done, a_app_138, 2026-11-06, 2026-11-11
    Backend#27 Second-hand listings API (Actual) :done, a_backend_27, 2026-11-06, 2026-11-11
    Backend#40 Unified product search n (Actual) :done, a_backend_40, 2026-11-06, 2026-11-11
    App#139 Product search page with ne (Actual) :done, a_app_139, 2026-11-06, 2026-11-18
    App#145 Post-to-sell form (photos, (Actual) :done, a_app_145, 2026-11-08, 2026-11-09
    App#148 Parts catalogue UI (list, f (Actual) :done, a_app_148, 2026-11-09, 2026-11-10
    Backend#25 Marketplace data model a (Actual) :done, a_backend_25, 2026-11-09, 2026-11-12
    App#141 Ads / sponsored partners pa (Actual) :done, a_app_141, 2026-11-10, 2026-11-11
    App#149 Error resolution card sugge (Actual) :done, a_app_149, 2026-11-10, 2026-11-11
    Backend#34 Composite indexes for se (Actual) :done, a_backend_34, 2026-11-10, 2026-11-13
    Backend#38 Part detail and compatib (Actual) :done, a_backend_38, 2026-11-10, 2026-11-14
    Backend#35 Second-hand listing CRUD (Actual) :done, a_backend_35, 2026-11-10, 2026-11-16
    Backend#44 Forum API categories, th (Actual) :done, a_backend_44, 2026-11-10, 2026-11-22
    Backend#42 Cart API (Actual) :done, a_backend_42, 2026-11-11, 2026-11-14
    Backend#29 Search ranking partner s (Actual) :done, a_backend_29, 2026-11-11, 2026-11-16
    Backend#37 Spare parts search and f (Actual) :done, a_backend_37, 2026-11-11, 2026-11-17
    App#17 Forum about concrete home ap (Actual) :done, a_app_17, 2026-11-12, 2026-11-16
    App#150 Forum UI categories, thread (Actual) :done, a_app_150, 2026-11-13, 2026-11-20
    App#142 Cart page and cart state (Actual) :done, a_app_142, 2026-11-14, 2026-11-15
    Backend#30 Diagnosis to suggested s (Actual) :done, a_backend_30, 2026-11-15, 2026-11-17
    Backend#36 Listing image upload and (Actual) :done, a_backend_36, 2026-11-16, 2026-11-17
    App#13 Sprint 2 documentation and p (Actual) :done, a_app_13, 2026-11-17, 2026-11-22
    App#144 Order confirmation and purc (Actual) :done, a_app_144, 2026-11-18, 2026-11-20
    Backend#41 Partner tiers, sponsored (Actual) :done, a_backend_41, 2026-11-18, 2026-11-21
```

## Sprint 3 Detail (Planned vs Actual)

```mermaid
gantt
    title Sprint 3 Schedule: Planned vs Actual
    dateFormat  YYYY-MM-DD
    axisFormat  %d/%m

    section Planned (Baseline)
    App#211 Persist appearance and acce (Plan) :p_app_211, 2026-11-25, 2026-11-26
    App#7 Bootstrap Web repository init (Plan) :p_app_7, 2026-11-25, 2026-11-26
    App#170 User-adjustable font size s (Plan) :p_app_170, 2026-11-25, 2026-11-27
    App#226 TalkBack audit meaningful c (Plan) :p_app_226, 2026-11-25, 2026-11-27
    App#230 Extract strings Auth, Profi (Plan) :p_app_230, 2026-11-25, 2026-11-27
    App#231 Extract strings Home, Chat, (Plan) :p_app_231, 2026-11-25, 2026-11-28
    App#18 ARcore implementation (Plan) :p_app_18, 2026-11-25, 2026-12-14
    App#214 Complete the dark palette a (Plan) :p_app_214, 2026-11-26, 2026-11-30
    App#210 Settings hub appearance, ac (Plan) :p_app_210, 2026-11-27, 2026-11-30
    App#232 Extract strings Market, Pro (Plan) :p_app_232, 2026-11-27, 2026-12-01
    App#2 Landing page design system re (Plan) :p_app_2, 2026-11-27, 2026-12-02
    App#227 Touch targets, focus order (Plan) :p_app_227, 2026-11-30, 2026-12-01
    App#239 ARCore SDK, capability chec (Plan) :p_app_239, 2026-11-30, 2026-12-02
    App#168 Dark mode (follow system + (Plan) :p_app_168, 2026-11-30, 2026-12-03
    App#19 Speech To Text (Plan) :p_app_19, 2026-12-01, 2026-12-02
    App#212 Apply theme, font scale and (Plan) :p_app_212, 2026-12-01, 2026-12-02
    App#219 Colour-vision filter engine (Plan) :p_app_219, 2026-12-01, 2026-12-03
    App#276 Upgrade Espresso and androi (Plan) :p_app_276, 2026-12-02, 2026-12-03
    App#1 Landing page app announcement (Plan) :p_app_1, 2026-12-02, 2026-12-04
    App#213 High-contrast appearance op (Plan) :p_app_213, 2026-12-02, 2026-12-04
    App#233 Spanish translation (values (Plan) :p_app_233, 2026-12-02, 2026-12-04
    Backend#94 Partner accounts API pro (Plan) :p_backend_94, 2026-12-02, 2026-12-04
    App#216 Font size control slider, p (Plan) :p_app_216, 2026-12-03, 2026-12-04
    App#215 Dark mode visual QA across (Plan) :p_app_215, 2026-12-03, 2026-12-07
    App#228 WCAG AA contrast audit acro (Plan) :p_app_228, 2026-12-03, 2026-12-07
    App#234 Catalan translation (values (Plan) :p_app_234, 2026-12-03, 2026-12-07
    App#240 AR session lifecycle, camer (Plan) :p_app_240, 2026-12-03, 2026-12-08
    App#220 Protanopia (red/green) colo (Plan) :p_app_220, 2026-12-04, 2026-12-05
    Backend#95 Audit log for partner an (Plan) :p_backend_95, 2026-12-04, 2026-12-05
    App#3 Landing page i18n (EN/ES/CA), (Plan) :p_app_3, 2026-12-04, 2026-12-08
    App#169 Multi-language support (i18 (Plan) :p_app_169, 2026-12-04, 2026-12-11
    App#16 Off-peak electricity tips (Plan) :p_app_16, 2026-12-05, 2026-12-08
    App#217 Font scaling audit and fixe (Plan) :p_app_217, 2026-12-07, 2026-12-08
    App#221 Deuteranopia (green/red) co (Plan) :p_app_221, 2026-12-07, 2026-12-08
    App#222 Tritanopia (blue/yellow) co (Plan) :p_app_222, 2026-12-07, 2026-12-08
    App#235 In-app language selector wi (Plan) :p_app_235, 2026-12-07, 2026-12-09
    Backend#96 Sponsored campaigns API (Plan) :p_backend_96, 2026-12-07, 2026-12-09
    App#4 Partner portal authentication (Plan) :p_app_4, 2026-12-07, 2026-12-10
    App#223 Grayscale mode (Plan) :p_app_223, 2026-12-08, 2026-12-09
    App#224 Colour tint mode with selec (Plan) :p_app_224, 2026-12-08, 2026-12-09
    App#229 Never rely on colour alone (Plan) :p_app_229, 2026-12-08, 2026-12-09
    App#236 Locale-aware formatting for (Plan) :p_app_236, 2026-12-09, 2026-12-10
    Backend#97 Sponsored performance st (Plan) :p_backend_97, 2026-12-09, 2026-12-11
    App#241 AR guide overlay, step navi (Plan) :p_app_241, 2026-12-09, 2026-12-16
    App#225 Colour-vision preview scree (Plan) :p_app_225, 2026-12-10, 2026-12-11
    App#237 Propagate the selected lang (Plan) :p_app_237, 2026-12-10, 2026-12-14
    App#5 Partner dashboard company pro (Plan) :p_app_5, 2026-12-10, 2026-12-16
    App#275 Sponsored product impressio (Plan) :p_app_275, 2026-12-11, 2026-12-12
    App#218 Font scaling audit and fixe (Plan) :p_app_218, 2026-12-14, 2026-12-15
    App#22 Appliance efficiency and con (Plan) :p_app_22, 2026-12-14, 2026-12-16
    App#238 Pseudolocale and RTL valida (Plan) :p_app_238, 2026-12-14, 2026-12-16
    App#6 Web CI/CD Vercel deployment, (Plan) :p_app_6, 2026-12-14, 2026-12-18
    App#277 OWASP ZAP security scan of (Plan) :p_app_277, 2026-12-16, 2026-12-18
    App#20 Support us / donations (Plan) :p_app_20, 2026-12-17, 2026-12-19
    App#14 Create Project Documentation (Plan) :p_app_14, 2026-12-18, 2026-12-19

    section Actual Execution
    App#211 Persist appearance and acce (Actual) :done, a_app_211, 2026-11-25, 2026-11-27
    App#18 ARcore implementation (Actual) :done, a_app_18, 2026-11-25, 2026-12-09
    App#231 Extract strings Home, Chat, (Actual) :done, a_app_231, 2026-11-26, 2026-11-27
    App#214 Complete the dark palette a (Actual) :done, a_app_214, 2026-11-26, 2026-12-30
    App#19 Speech To Text (Actual) :done, a_app_19, 2026-11-27, 2026-11-29
    App#7 Bootstrap Web repository init (Actual) :done, a_app_7, 2026-11-27, 2026-11-29
    App#210 Settings hub appearance, ac (Actual) :done, a_app_210, 2026-11-27, 2026-12-01
    App#232 Extract strings Market, Pro (Actual) :done, a_app_232, 2026-11-29, 2026-12-01
    App#230 Extract strings Auth, Profi (Actual) :done, a_app_230, 2026-11-30, 2026-12-02
    App#212 Apply theme, font scale and (Actual) :done, a_app_212, 2026-12-01, 2026-12-02
    App#219 Colour-vision filter engine (Actual) :done, a_app_219, 2026-12-01, 2026-12-02
    App#220 Protanopia (red/green) colo (Actual) :done, a_app_220, 2026-12-01, 2026-12-02
    App#239 ARCore SDK, capability chec (Actual) :done, a_app_239, 2026-12-01, 2026-12-03
    App#234 Catalan translation (values (Actual) :done, a_app_234, 2026-12-01, 2026-12-04
    Backend#94 Partner accounts API pro (Actual) :done, a_backend_94, 2026-12-01, 2026-12-04
    App#168 Dark mode (follow system + (Actual) :done, a_app_168, 2026-12-02, 2026-12-04
    App#213 High-contrast appearance op (Actual) :done, a_app_213, 2026-12-02, 2026-12-04
    App#216 Font size control slider, p (Actual) :done, a_app_216, 2026-12-03, 2026-12-04
    App#221 Deuteranopia (green/red) co (Actual) :done, a_app_221, 2026-12-03, 2026-12-04
    App#276 Upgrade Espresso and androi (Actual) :done, a_app_276, 2026-12-03, 2026-12-04
    App#16 Off-peak electricity tips (Actual) :done, a_app_16, 2026-12-04, 2026-12-08
    App#240 AR session lifecycle, camer (Actual) :done, a_app_240, 2026-12-04, 2026-12-10
    App#169 Multi-language support (i18 (Actual) :done, a_app_169, 2026-12-04, 2026-12-11
    App#233 Spanish translation (values (Actual) :done, a_app_233, 2026-12-05, 2026-12-07
    App#235 In-app language selector wi (Actual) :done, a_app_235, 2026-12-06, 2026-12-08
    App#5 Partner dashboard company pro (Actual) :done, a_app_5, 2026-12-06, 2026-12-15
    App#217 Font scaling audit and fixe (Actual) :done, a_app_217, 2026-12-08, 2026-12-09
    App#3 Landing page i18n (EN/ES/CA), (Actual) :done, a_app_3, 2026-12-08, 2026-12-10
    Backend#96 Sponsored campaigns API (Actual) :done, a_backend_96, 2026-12-08, 2026-12-10
    Backend#97 Sponsored performance st (Actual) :done, a_backend_97, 2026-12-08, 2026-12-10
    App#4 Partner portal authentication (Actual) :done, a_app_4, 2026-12-08, 2026-12-13
    App#6 Web CI/CD Vercel deployment, (Actual) :done, a_app_6, 2026-12-08, 2026-12-13
    App#1 Landing page app announcement (Actual) :done, a_app_1, 2026-12-09, 2026-12-10
    App#215 Dark mode visual QA across (Actual) :done, a_app_215, 2026-12-09, 2026-12-11
    App#2 Landing page design system re (Actual) :done, a_app_2, 2026-12-09, 2026-12-13
    App#237 Propagate the selected lang (Actual) :done, a_app_237, 2026-12-09, 2026-12-13
    App#241 AR guide overlay, step navi (Actual) :done, a_app_241, 2026-12-09, 2026-12-14
    App#236 Locale-aware formatting for (Actual) :done, a_app_236, 2026-12-10, 2026-12-11
    Backend#95 Audit log for partner an (Actual) :done, a_backend_95, 2026-12-10, 2026-12-12
    App#170 User-adjustable font size s (Actual) :done, a_app_170, 2026-12-10, 2026-12-15
    App#275 Sponsored product impressio (Actual) :done, a_app_275, 2026-12-11, 2026-12-12
    App#218 Font scaling audit and fixe (Actual) :done, a_app_218, 2026-12-13, 2026-12-15
    App#226 TalkBack audit meaningful c (Actual) :done, a_app_226, 2026-12-14, 2026-12-15
    App#22 Appliance efficiency and con (Actual) :done, a_app_22, 2026-12-14, 2026-12-17
    App#222 Tritanopia (blue/yellow) co (Actual) :done, a_app_222, 2026-12-15, 2026-12-16
    App#223 Grayscale mode (Actual) :done, a_app_223, 2026-12-15, 2026-12-16
    App#224 Colour tint mode with selec (Actual) :done, a_app_224, 2026-12-15, 2026-12-16
    App#229 Never rely on colour alone (Actual) :done, a_app_229, 2026-12-15, 2026-12-16
    App#238 Pseudolocale and RTL valida (Actual) :done, a_app_238, 2026-12-15, 2026-12-17
    App#225 Colour-vision preview scree (Actual) :done, a_app_225, 2026-12-16, 2026-12-17
    App#227 Touch targets, focus order (Actual) :done, a_app_227, 2026-12-16, 2026-12-17
    App#228 WCAG AA contrast audit acro (Actual) :done, a_app_228, 2026-12-16, 2026-12-17
    App#277 OWASP ZAP security scan of (Actual) :done, a_app_277, 2026-12-16, 2026-12-18
    App#14 Create Project Documentation (Actual) :done, a_app_14, 2026-12-17, 2026-12-19
    App#20 Support us / donations (Actual) :done, a_app_20, 2026-12-17, 2026-12-21
```

## Backlog Detail (Planned vs Actual)

```mermaid
gantt
    title Backlog Schedule: Planned vs Actual
    dateFormat  YYYY-MM-DD
    axisFormat  %d/%m

    section Planned (Baseline)
    App#50 Contextual prompt synthesize (Plan) :p_app_50, 2026-10-10, 2026-10-11
    App#52 Manual reader UI (Plan) :p_app_52, 2026-10-12, 2026-10-14
    App#57 Guide step image display UI (Plan) :p_app_57, 2026-10-12, 2026-10-20

    section Actual Execution
    App#57 Guide step image display UI (Actual) :done, a_app_57, 2026-10-16, 2026-10-20
```

