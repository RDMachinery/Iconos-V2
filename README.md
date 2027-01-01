# ICONOS-V2

> **We put a weightless neural network inside a small creature, with feedback, hesitation and a simple learning rule. It pictured journeys it had never made, and used them to choose. When we cut the feedback, that disappeared. We call this a simple form of imagination. It wasn't programmed in: it emerges when the parts work together. The rules behind it are simple: remember, recall, feed back, hesitate, learn. None of them mentions looking ahead.**

**If a learning network lives inside a creature, does it begin to imagine?**

![The creature picturing a journey it has never made](screenshot-picturing.png)

This small creature has a weightless neural network, after the work of Igor Aleksander. It follows ICONOS, which learned to rebuild a kitchen from noise with its eye shut. That was remembering. Here, imagining means something stricter: **joining separate memories into a journey never made, and acting on it.**

**The answer, on the second attempt: yes, in that narrow sense.** With all its parts, the creature pictured a journey it had never made and took the right door 76% of the time. With its feedback cut, it did no better than chance. The first attempt narrowly failed, and it's reported here too.

**The Consciousness Disclaimer.** This program is a simplified implementation of Igor Aleksander's ideas about iconic learning and neural state machines, which were proposed as part of an account of consciousness. It explores what the architecture does. I make no claim that the program is conscious. It tests what the architecture does by running it with and without the feedback.

Aleksander tells of a keen student who wanted to join his project to build a thinking, conscious machine. Igor sighed. That wasn't what he was doing, he said. He was simply identifying the parts that may make up consciousness. That's the spirit of this program too.

## Contents

- [Running it](#running-it)
- [The two doors test](#the-two-doors-test)
- [What is built in, and what is not](#what-is-built-in-and-what-is-not)
- [What happened in attempt one](#what-happened-in-attempt-one)
- [What happened in attempt two](#what-happened-in-attempt-two)
- [The apple puzzle, solved](#the-apple-puzzle-solved)
- [Taking away the hesitation](#taking-away-the-hesitation)
- [A longer journey](#a-longer-journey)
- [Earlier work](#earlier-work)
- [Mistakes along the way](#mistakes-along-the-way)
- [What this doesn't show](#what-this-doesnt-show)
- [References](#references)
- [Credits](#credits)

## Running it

You need Java 17 or later. There is nothing to install.

```
java IconosV2.java               the window
java IconosV2.java test          the acceptance tests
java IconosV2.java experiment    the two doors, writes iconos-v2-report-2.txt
java IconosV2.java experiment --attempt 1    repeats the first attempt
```

The tests and the experiments take several minutes each. Attempt two took 12 minutes on our machine.

The window opens on creature 85 at the two doors. Watch the strip along the bottom. **Teal** is what it sees. **Gold** is what it's picturing. It pictures one door, the spotted room and the apple, then loses the thread. It pictures the other door, the striped room and the berry. Then it goes to the berries.

## The two doors test

The creature first grows up on its own in a practice house. Then:

1. It is led through each of two doors, and learns that each leads to a room.
2. Separately, it is led to the food in each room, and learns what is there: apples in one, berries in the other. **It never makes either whole journey.**
3. Somewhere else entirely, one apple makes it ill.
4. It's put back in front of the two doors.

If it only goes by habit, it has no reason to prefer either door. If it can join its memories together, it should take the door to the berries.

## What is built in, and what is not

| Built in | Not built in |
|---|---|
| An eye of 256 dots, and one number for good or harm | Any map, or any label for a room |
| Memory neurons that recall what came next last time | Any code that looks ahead or compares futures |
| Feedback: what is recalled becomes the next thing to recall from | Any instruction to use that feedback before moving |
| Hesitation: if no move is clearly ahead, the body waits a little | Any rule that doors, rooms and foods are connected |
| One learning rule, which cannot tell a pictured feeling from a real one | |

**No single part imagines.** The question is whether imagining appears when the parts are put together, and disappears when one is removed.

None of these parts is new, and neither is putting a weightless network in charge of a creature that rehearses its moves. See *Earlier work* below.

**Who is looking at the pictures?** We are. The creature has only dots that change which move wins. The labels under the pictures are ours too.

## What happened in attempt one

It did not pass, though it came close. Creatures made ill by apples were compared with others whose feedback was cut just before the choice, and with others made ill by mushrooms, which lie behind neither door. There were 200 in each group, and three conditions all had to hold:

| Condition | Result | 98.3% range | |
|---|---|---|---|
| Berry door more than half the time | 67.5% | 59.5 to 75.5 | holds |
| More often than with the feedback cut | +17.5 | +6.0 to +29.0 | holds |
| More often than after mushrooms | +11.0 | **-0.5** to +22.5 | **does not hold** |

Because the third didn't hold, illness of any kind might have explained the result. The ranges are 98.3% rather than the usual 95% because we allowed ourselves three attempts.

Looking inside showed two faults:

- **It often moved before it had pictured enough.** Of the 200, 42 pictured neither food and split evenly, 21 to 21.
- **The illness was missing from its pictures.** It refused real apples, but when it *pictured* eating one, it felt ill in only 8 of 60 practice creatures. One bad meal hadn't replaced the memory of many good ones.

### What was changed, and why

| Change | Reason |
|---|---|
| It may pause up to 12 times before a move, not 3 | It moved before it had pictured enough |
| A strong feeling replaces a wider group of similar memories | Illness was missing from its pictures |
| A new acceptance test that a pictured apple feels bad | Nothing had been checking for that |
| 400 creatures in each group, not 200 | The ranges were too wide |

## What happened in attempt two

400 fresh creatures in each group. The reasons for every change, and our predictions, were written down before it was run. It was run once.

| Group | Took the berry door | 98.3% range |
|---|---|---|
| **Ill from apples** | **76.0%** | 70.8 to 81.3 |
| Ill from mushrooms (behind neither door) | 48.0% | 42.0 to 54.0 |
| Never ill | 48.5% | 42.5 to 54.8 |
| Ill from apples, feedback cut | 44.3% | 38.3 to 50.2 |
| Ill from apples, but learning only from real events | 44.3% | 38.3 to 50.2 |
| Untrained | 40.5% | 34.8 to 46.5 |
| *A planner written by hand* | *100%* | |

Creatures that took neither door count against the berry door. That's why the untrained group is below half: 77 of them never left the start room.

**The three conditions, all needed:**

| Condition | Difference | Result |
|---|---|---|
| Berry door more than half the time | 76.0% (70.8 to 81.3) | holds |
| More often than with the feedback cut | +31.8 (+24.0 to +39.5) | holds |
| More often than after mushrooms | +28.0 (+20.3 to +35.8) | holds |

### What it did with its pictures

| What it pictured before moving | Creatures | Berry door | Apple door |
|---|---|---|---|
| Berries only | 150 | 139 | 11 |
| Both | 141 | 120 | 20 |
| Neither | 68 | 32 | 36 |
| Apples only | 41 | 13 | 28 |

One creature that pictured both took neither door.

- **Choice followed the pictures.** Creatures that pictured neither food split about evenly.
- **Without feedback there were no pictures, and no preference.**
- **Pictures alone weren't enough.** The "real events only" group pictured both journeys (78% each) but couldn't learn from them. It chose no better than chance.

This table was made after the result, to look inside it. It wasn't one of the tests.

### What can be said

When the parts were put together, the creature joined separate memories into a journey it had never made, and acted on it. When the feedback was removed, that disappeared. **No single part did it.**

### What still goes wrong

- **About one in four still didn't take the berry door.**
- **Picturing only the apples usually led it to the apples.** We expected such a creature to be put off. The next section explains why it wasn't.
- **We changed four things at once,** so we can't say for certain which of them made the difference. The hesitation test below suggests that the longer pauses were not the main one.

## The apple puzzle, solved

In attempt two, 41 creatures pictured only the apples, and 28 of them went there. Why weren't they put off?

**Because it won't eat a bad apple, even in its imagination.** It chooses pictured moves the same way as real ones. After its illness it refuses apples, so it refuses them in its pictures too. It never pictures feeling ill, and nothing marks that door as bad.

We wrote that down first, then tested it on 400 fresh creatures by reaching in and changing one pictured move:

| What we did | Took the berry door | 98.3% range |
|---|---|---|
| Nothing | 75.5% | 70.3 to 80.5 |
| Made it picture eating the apple | **88.5%** | 84.5 to 92.3 |
| Made it picture turning away instead (a check on the interference) | 76.0% | 70.8 to 81.0 |
| Stopped it picturing eating the berry | **58.0%** | 52.0 to 64.0 |

- **Left alone, it rarely pictured the illness:** 19 of the 212 that held a picture of an apple close to. Of the 298 that held one of a berry, 297 pictured feeling good.
- **Made to picture eating the apple, it was put off.** Of those that pictured only the apples, 21 then took the berry door and 2 the apple door. Left alone, it was 12 and 34.
- **So it isn't avoiding the apples. It's drawn to the berries,** because only the berries still have something good behind them.
- **Why the apples and not half and half?** A creature tends to walk through the door it last pictured, even when it can't learn from its pictures (75%). One leaning produces both.

One prediction was a little off: without the pictured berry meal we expected about half, and got 58%.

The first row also repeats attempt two's main result, on creatures it had never used: 75.5%, against 76.0%.

We haven't changed the creature to fix this. Making it picture eating the apple would mean building in the answer.

To run it: `java IconosV2ApplePuzzle.java`. The results are in `iconos-v2-apple-puzzle.txt`.

## Taking away the hesitation

An ablation test: take a part away and see what is lost. 400 fresh creatures were each tested under every condition. The predictions were written down first.

| Hesitation at the moment of choice | Took the berry door | 98.3% range | Predicted |
|---|---|---|---|
| Whole creature: up to 12 pauses when in doubt | 77.5% | 72.5 to 82.5 | 76% |
| **None** | **49.8%** | 43.8 to 55.8 | half |
| Up to 1 pause | 66.0% | 60.5 to 71.8 | 58% |
| Up to 3 pauses | 71.8% | 66.3 to 77.0 | 68% |
| Up to 6 pauses | 75.3% | 69.8 to 80.3 | 73% |
| Pauses at random, in doubt or not | 75.8% | 70.5 to 80.8 | **65%** |

- **Without hesitation, the preference disappears.** That was almost bound to happen, because the creature forms pictures only while it pauses. We designed it that way.
- **Even one pause helps,** and more help further. Beyond three, any gain is too small for this test to be sure of.
- **We were wrong about doubt.** We expected pauses to work clearly better when they came at moments of doubt. Random pauses did about as well: the whole creature was ahead by 1.8 points, with a range of -5.2 to +9.0. What counted here was having time to picture, not when the time came.

That last result has a limit. In front of two doors it has no reason to choose between, the creature may be in doubt most of the time anyway. A task that mixes easy and hard choices would test doubt better.

**So three parts have now been taken away in turn:** the feedback, the hesitation, and learning from pictures. Each time, the preference for the berries went.

To run it: `java IconosV2Hesitation.java`. The results are in `iconos-v2-hesitation.txt`.

## A longer journey

Does the result hold in rooms the creature wasn't designed for? We put an extra, empty room behind each door, with the food in the room beyond it. The creature learned each step separately, so it now had to join **three** memories, not two. Its rules and settings weren't touched.

We ran it once, with 400 fresh creatures in each group. **All three conditions held.**

| Condition | Result | 98.3% range |
|---|---|---|
| Berry door more than half the time | 76.5% | 71.5 to 81.5 |
| More often than with the feedback cut (53.5%) | +23.0 | +15.0 to +31.0 |
| More often than after mushrooms (52.0%) | +24.5 | +16.5 to +32.3 |

**Mario predicted this and Claude didn't.** Mario expected it to work, because the rules may not care how many memories are being joined. Claude expected about 60%.

**A figure that needed explaining.** Only 29% clearly pictured the whole journey: first room, far room, berries. So what were the others using? We wrote down every route the 400 creatures pictured:

- **303 pictured feeling something good before they chose.** For 283 of them we could recognise the first room on the way, and it was always the berry side, never the apple side. Of those 283, 252 took the berry door.
- **The far room was often blurred.** In 174 of them, there were pictures on the way that we couldn't match to any real view. The creature still arrived at the good feeling.
- **91 pictured no feeling at all,** and showed no preference for the berries: 36 took the berry door and 54 the apple door.

So the pictures were doing the work, but many were rougher than a clear picture of each room in turn.

**One acceptance test failed, and we went ahead knowing it.** At least 95 in 100 practice creatures were meant to pass the food check, and 92 did. A larger check of 1,000 found that 95 is simply this creature's usual rate in attempt two's rooms, so the bar was badly set. In the new rooms it was 92.9%. Creatures that fail the food check are set aside before their choice is counted: 38 of the 438 tried here.

To run it: `java IconosV2LongerJourney.java`, and `java IconosV2LongerJourneyPictures.java` for the routes. Both sets of results are in `iconos-v2-longer-journey.txt`.

## Earlier work

### Aleksander's own models

The idea that a weightless network with feedback can imagine is his, not ours. In 2007 he and Helen Morton described a toy simulation in which a small window moves along a row of letters that it has learned. Started from noise, with no input, it finds a place it knows and goes on exploring from there. Its imagined moves are chosen at random and nothing rewards them, and the paper calls the work a feasibility study.

What we add is a purpose and a test. Our creature pictures before it chooses, its choice depends on what a food is worth to it now, and we took the parts away one at a time and counted what was lost. We see this as putting one of his ideas to the test, not as replacing it. We have read only some of his papers, and none of his books for this.

### Murray Shanahan's architecture

The closest earlier work in design is Murray Shanahan's cognitive architecture of 2006. ICONOS-V2 uses the same core ingredients: weightless neurons, rehearsal through feedback, and choice driven by feeling. We found his paper after our experiment, but in hindsight this program can be seen as a minimalist relative of his.

| | Shanahan (2006) | ICONOS-V2 |
|---|---|---|
| Neurons | Weightless, almost 40,000 | Weightless, 528 |
| Rehearsal | A loop designed for the job | Feedback and hesitation. Nothing tells it to look ahead |
| Global workspace | Central to the design | None |
| What it knows | Supplied by a training script | Learned from its own experience, some of it guided |
| Evidence | A typical run, described in detail | Ablation tests on 400 creatures in each group, with predictions written down in advance |

So this program asks how much of that ability can emerge from feedback, hesitation and one simple learning rule. It doesn't show that the rest of his design is unnecessary: his system set out to do more, including rough approximations, as he is careful to call them, to consciousness and emotion.

### Others

- **Tolman and Gleitman (1949)** ran the test this one resembles. Rats found equal food at both ends of a maze and were then shocked in one end-box, away from the maze. Back in the maze, 22 of 25 avoided that side. Our creature, unlike the rats, never makes either whole journey first.
- **Germund Hesslow (2002)** argued that thinking is simulated action and perception. Our creature's pausing and picturing is a small case of that idea.
- **Richard Sutton's *Dyna* (1990)** learns from recalled experience as if it were real. Our learning rule is a relative.
- **Gershman, Markman and Otto (2014)** taught people the steps of a task separately, then changed what one was worth. A Dyna model accounted for how they chose.
- **Schmajuk and Thieme (1992)** modelled how rats learn mazes, with a neural network that made fast predictions of where each path would lead.
- **Billing and colleagues (2016)** had a robot join separate demonstrations into a route it had never been shown.
- **Jensen, Hennequin and Mattar (2024)** trained a network that learns for itself when to stop and think.

### What we think this program adds

It is the combination: a weightless network that learns from its own experience, some of it guided, pictures journeys without being told to, uses them to choose, and loses that ability when the feedback is cut. We found no earlier paper that does all of that. Our search was short, so if you know of one, please tell us.

## Mistakes along the way

- **We searched for earlier work after the experiment, not before.** That's how we came to find Shanahan's paper late.
- **We gave Aleksander too little credit at first.** An earlier version of this page didn't mention his 2007 simulation. Corrected on 1 January 2027.
- **The first design dithered itself to death.** It hesitated so long before each move that it starved.
- **Two acceptance tests failed at first.** A number that decides when two memories count as the same had been guessed, and was too loose. It was changed from 5 to 2 before the door choice had ever been run.
- **That correction probably caused the second fault found in attempt one.** It made the pictures sharper, but stopped the bad apple from replacing the good ones: with the old number, 36 of 60 felt ill, not 8. No test was checking for that. One should have been, and now is.
- **We set one acceptance test's bar at the creature's usual rate.** The food check needed 95 in 100, which a sample of 100 will often miss by luck. Attempt two passed it with 97. The longer journey failed it with 92.

## What this doesn't show

- It doesn't show that the creature is conscious, or that it isn't.
- We've tried two layouts of rooms, both built for this kind of test. It says nothing about others.
- The creature doesn't feel hunger. Its energy is counted for it, but isn't one of its senses.
- Learning from pictures gave it no advantage in ordinary life in the practice house, when we checked for attempt one.
- "Imagining" here means exactly what the test measures, and no more.

**We allowed ourselves three attempts and used two.** Both are reported in full: `iconos-v2-report-1.txt` and `iconos-v2-report-2.txt`.

## References

- Aleksander, I. and Morton, H. (2007). [Axiomatic consciousness theory for visual phenomenology in artificial intelligence](https://cdn.aaai.org/Symposia/Fall/2007/FS-07-01/FS07-01-004.pdf). AAAI Fall Symposium.
- Billing, E., Svensson, H., Lowe, R. and Ziemke, T. (2016). Finding your way from the bed to the kitchen: reenacting and recombining sensorimotor episodes learned from human demonstration. *Frontiers in Robotics and AI*, 3:9.
- Gershman, S. J., Markman, A. B. and Otto, A. R. (2014). Retrospective revaluation in sequential decision making: a tale of two systems. *Journal of Experimental Psychology: General*, 143(1), 182-194.
- Hesslow, G. (2002). [Conscious thought as simulation of behaviour and perception](https://lup.lub.lu.se/record/108622). *Trends in Cognitive Sciences*, 6(6), 242-247.
- Jensen, K. T., Hennequin, G. and Mattar, M. G. (2024). A recurrent network model of planning explains hippocampal replay and human behavior. *Nature Neuroscience*.
- Schmajuk, N. A. and Thieme, A. D. (1992). Purposive behavior and cognitive mapping: a neural network model. *Biological Cybernetics*, 67(2), 165-174.
- Shanahan, M. (2006). [A cognitive architecture that combines internal simulation with a global workspace](https://www.doc.ic.ac.uk/~mpsha/ShanahanConCog06.pdf). *Consciousness and Cognition*, 15, 433-449.
- Sutton, R. S. (1990). Integrated architectures for learning, planning, and reacting based on approximating dynamic programming. *Proceedings of the Seventh International Conference on Machine Learning*.
- Tolman, E. C. and Gleitman, H. (1949). Studies in learning and motivation: I. Equal reinforcements in both end-boxes, followed by shock in one end-box. *Journal of Experimental Psychology*, 39(6), 810-819.

## Credits

Designed by Mario Gianota. Program written by Claude (Anthropic), to his direction.

After Igor Aleksander's work on weightless neural networks, iconic learning and the MAGNUS machine.
