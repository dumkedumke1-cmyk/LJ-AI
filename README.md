# LJ AI — Android V1.0 (protótipo)

Este é o projeto-fonte Android nativo do LJ AI. A versão inicial implementa:
- Interface inicial;
- Solicitação de permissão de sobreposição;
- Captura de tela com autorização explícita do Android (MediaProjection);
- Serviço em primeiro plano com notificação;
- Janela flutuante;
- Medição básica de brilho médio da tela, atualizada aproximadamente uma vez por segundo.

## Limitações desta versão
Esta versão **não reconhece símbolos do Wild Bandito, não lê resultados de rodadas e não prevê resultados**. É apenas a base funcional de captura e análise visual simples. O OCR e o reconhecimento de símbolos serão etapas posteriores, usando imagens capturadas com autorização.

## Abrir e compilar
1. Extraia o ZIP.
2. Abra a pasta `LJ_AI_Android` no Android Studio.
3. Aguarde o Gradle Sync. É necessário Android SDK Platform 36 e JDK 17 ou superior.
4. Execute em um dispositivo Android 8.0 ou superior.
5. No aplicativo, toque em **INICIAR LEITURA**.
6. Autorize “Exibir sobre outros apps” quando solicitado.
7. Toque em **INICIAR LEITURA** novamente e confirme a captura de tela na janela oficial do Android.
8. Para parar, volte ao LJ AI e toque em **PARAR LEITURA**.

O Android pode ocultar conteúdo protegido por DRM ou marcado como seguro. A captura respeita as restrições do sistema e não tenta contorná-las.

## Identificação
- Nome: LJ AI
- Application ID: `com.ljai.assistant`
- Versão: 1.0
- Min SDK: 26
- Compile SDK: 36
- Target SDK: 35
