# Política de Privacidade — VibroRpm

**Data de Vigência:** 28 de dezembro de 2026
**Desenvolvedor:** Northfield Software LTD (Maani Singh), 89 Queens Head Road, Birmingham, Reino Unido
**Contato de Suporte e Privacidade:** maanindersinghsidhu@gmail.com
**URL Web Oficial:** https://maaninsinghsidhu.github.io/northfield-software-ltd/privacy-policy.html#vibro-rpm

## 1. Arquitetura 100% Offline e Sem Rastreamento
O VibroRpm foi projetado para realizar análises FFT de vibração, cálculos de falhas cinemáticas de rolamentos, avaliação de velocidade RMS ISO 10816 e armazenamento local de instantâneas **100% offline em seu dispositivo**. O VibroRpm não contém **SDKs de publicidade** nem **rastreadores de análise de comportamento de terceiros**.

## 2. Permissões de Sensores e Microfone
- **Acelerómetro (`SensorManager`)**: Processado exclusivamente na memória do seu dispositivo para calcular espectros FFT de velocidade RMS. Formas de onda de séries temporais brutas não são enviadas.
- **Microfone (`android.permission.RECORD_AUDIO`)**: Estritamente opcional. Acessado apenas quando você muda explicitamente do Simulador de Bancada para a Fusão Dupla ao Vivo e concede a permissão. Quadros de áudio são transformados em memória em espectros de frequência e descartados imediatamente.

## 3. Recursos Pro Opcionais (Google Play Billing, Firebase AI Logic e Cloud Sync)
- **Google Play Billing**: Assinaturas e entitlements de compra única são processados diretamente pelo Google Play. A Northfield Software LTD não coleta nem armazena dados de cartões de pagamento.
- **Scanner de Placa de Motor IA (Pro)**: Quando você seleciona voluntariamente a foto da placa de um motor e toca em Escanear Placa, essa imagem e o resumo de picos espectrais atuais são enviados por TLS criptografado para o Google Firebase AI Logic (`gemini-2.5-flash`) exclusivamente para retornar metadados estruturados de motores/rolamentos e notas de triagem.
- **Login Opcional com Google e Sincronização Cloud (Pro)**: Estritamente opcional na aba IA e Sync. Perfis de máquinas, instantâneas FFT salvas e rolamentos personalizados de usuários autenticados são armazenados em um banco de dados Cloud Firestore isolado por tenant (`vibro-rpm` sob `fleet-04-maani`) acessível apenas à sua conta autenticada (`request.auth.uid`).

## 4. Exportação e Exclusão de Dados
Você pode exportar seu JSON de frota, CSV ou relatórios de inspeção PDF a qualquer momento ou excluir inspeções e máquinas individuais no aplicativo. Para solicitar a exclusão de registros de conta sincronizados na nuvem, entre em contato com `maanindersinghsidhu@gmail.com`.
