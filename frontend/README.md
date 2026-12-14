# Zabıta Denetim Sistemi Frontend

React, TypeScript ve Vite ile geliştirilen Türkçe, responsive kullanıcı arayüzüdür.

## Çalıştırma

Backend `http://localhost:8080` adresinde çalışırken:

```bash
cd frontend
pnpm install
pnpm dev
```

`http://localhost:5173/` giriş gerektirmeyen vatandaş portalıdır.
`http://localhost:5173/login` yalnız personel girişidir. Vite, `/api`
isteklerini backend'e proxy eder.

## Doğrulama

```bash
pnpm lint
pnpm build
```

`build`, TypeScript tip kontrolünü ve production bundle üretimini birlikte
çalıştırır. Üretilen `dist/` klasörü Git'e eklenmez.

## Klasörler

- `src/api`: Backend HTTP isteklerini yöneten ortak API client.
- `src/auth`: JWT içinden kullanıcı bilgisini okuyan oturum yönetimi.
- `src/App.tsx`: Vatandaş portalı, işletme detayı, personel girişi ve panel.
- `src/App.css`: Masaüstü, tablet ve mobil responsive tasarım.

Vatandaş portalı token kullanmaz. Gerçek parola veya token kaynak koda yazılmaz.
Personel access ve refresh tokenları yalnızca
tarayıcı sekmesinin `sessionStorage` alanında tutulur; sekme kapanınca silinir.
