# Contribuindo

Obrigado por considerar uma contribuição ao Tormenta Livros.

## Antes de alterar

- Mantenha o foco em biblioteca e leitura de Tormenta20.
- Não misture materiais de outras edições/sistemas no acervo principal.
- Não adicione itens sem endereço de leitura funcional.
- Não altere ou remova dados pessoais do usuário durante migrações.
- Não envie PDFs, capas, ilustrações, logotipos ou outros materiais de terceiros sem licença adequada.

## Organização

- `domain`: modelos e contratos, sem dependência da interface.
- `data/local`: catálogo inicial e persistência local.
- `browser`: integração JCEF e políticas de navegação.
- `ui`: componentes e telas Compose.

## Verificações

Antes de enviar uma alteração, execute:

```powershell
.\gradlew.bat :desktop:compileKotlinDesktop
.\gradlew.bat :desktop:run
```

Para alterações no empacotamento, valide também `:desktop:packageExe` em Windows.
