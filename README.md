# Five Stars Port

Launcher Android experimental para preparar a execução de GTA V Legacy no Android.

> **Estado atual:** primeira etapa do launcher. A seleção da pasta do jogo e a interface estão implementadas. O runtime Windows/ARM64, tradução x86-64, Wine/Proton, DXVK/Vulkan e a inicialização real do GTA V ainda não estão integrados. Este APK inicial não executa o jogo.

## Requisitos de desenvolvimento
- Android Studio
- JDK 17
- Android SDK 35
- Gradle 8.9

## Build
```bash
gradle assembleDebug
```

O APK de debug será gerado em `app/build/outputs/apk/debug/app-debug.apk`.

## Etapas
1. Launcher e seleção da pasta do GTA V.
2. Validação dos arquivos principais e diagnóstico do dispositivo.
3. Integração e validação do runtime Windows/ARM64.
4. Integração gráfica Vulkan/DXVK e áudio.
5. Testes de inicialização e otimização.

A pasta original do jogo deve ser preservada. Trabalhe com uma cópia para testes.
