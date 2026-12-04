# SPDX-FileCopyrightText: 2026 Sebastien Rousseau <sebastienrousseau@users.noreply.github.com>
# SPDX-License-Identifier: Apache-2.0

JAVAC ?= javac
JAVA ?= java
JAVAC_FLAGS := --release 21 -encoding UTF-8 -Xlint:all -Werror

MAIN_CLASSES := target/classes
TEST_CLASSES := target/test-classes
EXAMPLE_CLASSES := target/example-classes
FUZZ_CLASSES := target/fuzz-classes

MAIN_SOURCES := $(wildcard src/main/java/com/satellion/passmcp/sdk/*.java)
TEST_SOURCES := $(wildcard src/test/java/com/satellion/passmcp/sdk/*.java)
EXAMPLE_SOURCES := $(wildcard examples/*.java)
FUZZ_SOURCES := $(wildcard src/fuzz/java/com/satellion/passmcp/sdk/*.java)

LOCAL_ECOSYSTEM := $(abspath ../../Go/passmcp/ecosystem.json)
ifneq ($(wildcard $(LOCAL_ECOSYSTEM)),)
PASSMCP_ECOSYSTEM_URL ?= file://$(LOCAL_ECOSYSTEM)
endif

.PHONY: all check build lint test fuzz-replay reuse family lockstep example clean

all: check

check: lint test fuzz-replay reuse family lockstep example

build:
	@mkdir -p $(MAIN_CLASSES)
	$(JAVAC) $(JAVAC_FLAGS) -d $(MAIN_CLASSES) $(MAIN_SOURCES)

lint: build
	@mkdir -p $(TEST_CLASSES) $(EXAMPLE_CLASSES)
	$(JAVAC) $(JAVAC_FLAGS) -cp $(MAIN_CLASSES) -d $(TEST_CLASSES) $(TEST_SOURCES)
	$(JAVAC) $(JAVAC_FLAGS) -cp $(MAIN_CLASSES) -d $(EXAMPLE_CLASSES) $(EXAMPLE_SOURCES)
	@mkdir -p $(FUZZ_CLASSES)
	$(JAVAC) $(JAVAC_FLAGS) -cp $(MAIN_CLASSES) -d $(FUZZ_CLASSES) $(FUZZ_SOURCES)

test: lint
	$(JAVA) -ea -cp $(MAIN_CLASSES):$(TEST_CLASSES) com.satellion.passmcp.sdk.SdkTestRunner

# Replays the committed seed corpus through the Jazzer targets without Jazzer;
# ClusterFuzzLite (.clusterfuzzlite/) runs the same targets under Jazzer in CI.
fuzz-replay: lint
	$(JAVA) -ea -cp $(MAIN_CLASSES):$(FUZZ_CLASSES) com.satellion.passmcp.sdk.FuzzReplay fuzz/corpus

reuse:
	reuse lint

family:
	PASSMCP_ECOSYSTEM_URL="$(PASSMCP_ECOSYSTEM_URL)" ./scripts/family.sh

lockstep:
	./scripts/lockstep.sh

example: lint
	$(JAVA) -ea -cp $(MAIN_CLASSES):$(EXAMPLE_CLASSES) Quickstart

clean:
	rm -rf target
