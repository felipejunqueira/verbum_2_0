.POSIX:
.SILENT:

# ----------------------------------------------------------------
# Makefile: Livro Matriz — IA Neuro-Simbolica & Orbis-4 (LuaLaTeX)
# ----------------------------------------------------------------

.PHONY: help all build pdf build-latex check clean distclean

APP        = Livro Matriz
VERSION    = 1.0.0
STYLE_DIR  = style
BUILD_DIR  = build
OUT_DIR    = .
OUT_PDF    = Matriz.pdf
MAIN_TEX   = main.tex
LUA_ENGINE = lualatex
LUA_FLAGS  = -interaction=nonstopmode -halt-on-error

### ================================
### HELP & DOCUMENTATION
### ================================
help:
	_e=$$(awk 'BEGIN{printf "%c",27}'); \
	cmd() { printf "    $${_e}[36mmake %-22s$${_e}[0m %s\n" "$$1" "$$2"; }; \
	sec() { printf "\n  $${_e}[1;33m%s$${_e}[0m\n" "$$1"; }; \
	printf "\n  $${_e}[1;37m%s — Compilador LuaLaTeX (v%s)$${_e}[0m\n" "$(APP)" "$(VERSION)"; \
	printf "  ============================================================\n"; \
	sec "Compilacao:"; \
	cmd "all"            "Compila $(OUT_PDF) via lualatex (dupla passagem isolada em $(BUILD_DIR)/)"; \
	cmd "build"          "Alias para all"; \
	cmd "pdf"            "Alias para all"; \
	cmd "build-latex"    "Compila $(OUT_PDF) em dist/ (pronto para CI)"; \
	sec "Qualidade & Diagnostico:"; \
	cmd "check"          "Valida lualatex, integridade do PDF e ausencia de erros/refs no log"; \
	sec "Manutencao & Limpeza:"; \
	cmd "clean"          "Remove intermediarios de compilacao ($(BUILD_DIR)/)"; \
	cmd "distclean"      "Remove $(BUILD_DIR)/, dist/ e $(OUT_PDF)"; \
	echo ""

### ================================
### BUILD ORCHESTRATION
### ================================
all:
	set -e; \
	if ! command -v $(LUA_ENGINE) > "/dev/null" 2>&1; then \
		printf 'Erro: %s nao encontrado no PATH.\n' "$(LUA_ENGINE)" >&2; \
		exit 1; \
	fi; \
	mkdir -p "$(BUILD_DIR)" "$(OUT_DIR)"; \
	printf '[build] %s -> %s/%s (LuaLaTeX, 3 passagens para convergencia do Sumario)\n' "$(MAIN_TEX)" "$(OUT_DIR)" "$(OUT_PDF)"; \
	TEXINPUTS=".:$(STYLE_DIR):$${TEXINPUTS:-}" \
		$(LUA_ENGINE) $(LUA_FLAGS) -output-directory="$(BUILD_DIR)" "$(MAIN_TEX)" > "$(BUILD_DIR)/build.log" 2>&1; \
	TEXINPUTS=".:$(STYLE_DIR):$${TEXINPUTS:-}" \
		$(LUA_ENGINE) $(LUA_FLAGS) -output-directory="$(BUILD_DIR)" "$(MAIN_TEX)" >> "$(BUILD_DIR)/build.log" 2>&1; \
	TEXINPUTS=".:$(STYLE_DIR):$${TEXINPUTS:-}" \
		$(LUA_ENGINE) $(LUA_FLAGS) -output-directory="$(BUILD_DIR)" "$(MAIN_TEX)" >> "$(BUILD_DIR)/build.log" 2>&1; \
	cp "$(BUILD_DIR)/main.pdf" "$(OUT_DIR)/$(OUT_PDF)"; \
	printf '[ok] %s/%s pronto!\n' "$(OUT_DIR)" "$(OUT_PDF)"

build: all

pdf: all

build-latex:
	$(MAKE) all OUT_DIR=dist

### ================================
### QUALITY & VERIFICATION
### ================================
check:
	set -e; \
	command -v $(LUA_ENGINE) > "/dev/null" 2>&1 || { printf 'Erro: %s ausente.\n' "$(LUA_ENGINE)" >&2; exit 1; }; \
	if [ ! -s "$(OUT_DIR)/$(OUT_PDF)" ]; then \
		printf 'Erro: %s/%s ausente ou vazio. Execute make all primeiro.\n' "$(OUT_DIR)" "$(OUT_PDF)" >&2; \
		exit 1; \
	fi; \
	if [ -f "$(BUILD_DIR)/main.log" ] && grep -E '^(![ ]|LaTeX Warning: There were undefined references)' "$(BUILD_DIR)/main.log" > "/dev/null" 2>&1; then \
		printf 'Erro: falhas ou referencias indefinidas detectadas em %s/main.log.\n' "$(BUILD_DIR)" >&2; \
		exit 1; \
	fi; \
	printf '[ok] Verificacao concluida: %s/%s integro e log limpo.\n' "$(OUT_DIR)" "$(OUT_PDF)"

### ================================
### CLEANUP
### ================================
clean:
	rm -rf "$(BUILD_DIR)"

distclean: clean
	rm -rf dist "$(OUT_DIR)/$(OUT_PDF)"
