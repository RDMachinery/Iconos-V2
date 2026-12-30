# ICONOS

**Iconic COgnition Neural Observation System: watch a neural machine form pictures of its world, then shut its eye and see what it can bring to mind.**

![ICONOS imagining](screenshot-imagining.png)

A small round eye explores a kitchen. Behind it is a sheet of 1,020 simple memory neurons whose state is fed back to itself. While the eye is open, the network's state is made to copy what the eye sees. This is *iconic learning*. Then you shut the eye, and only the feedback is left to keep a thought alive.

ICONOS is a descendant of Igor Aleksander's Magnus, a neural state machine from the 1990s. It is not a reconstruction, and nothing it does is evidence about how Magnus behaved. It makes no claim to be conscious.

## Running it

You need Java 17 or later. There is nothing to install or build.

```
java Iconos.java               opens the window
java Iconos.java test          checks that the program does what it says (a minute or two)
java Iconos.java experiment    runs the experiments and writes a report
```

## Things to try

1. Let it explore, or press **Finish exploring**.
2. **Shut the eye** with the space bar, then use the **arrow keys**. The dashed orange circle shows where its thoughts are.
3. Press **Start from noise** and watch a view come clear.
4. Set **Moves** to *no signal* and watch a clear thought dissolve.
5. Raise **Damage** to see how many neurons it can lose, then press **Repair**.
6. Click any dot in "What the network is thinking" to open up that neuron.
7. **Open picture** and let it explore something of your own.

## What you are looking at

| Panel | What it shows |
| --- | --- |
| The kitchen | Blue: where the eye is. Dashed orange: where its thoughts are |
| What the eye sees / What the network is thinking | The view, and the network's state. Red dots differ from the closest view it learned |
| Clarity | How well its state matches any view it has learned |
| Remembered views | The views and moves it has learned, with a trail of its latest thoughts |
| Inside one neuron | What one neuron samples, its closest memory, and why it fired |

Anything marked *observer* is worked out by us from outside. **The network is never told where its eye is, and does not know where its thoughts are.**

## How a neuron works

Each neuron samples 32 points of the view and 64 points of the network's last state, chosen at random when the network is made. It stores what it meets, with the answer it should give. Later, it finds the closest thing it has stored and gives that answer. There are no weights. Every neuron decides alone, so a clear picture appears only if they settle on the same one together.

## The question it is built to answer

**Does it matter that the inner state is a picture?** The experiment compares networks that store pictures with networks that store the same pictures with their dots shuffled, or meaningless codes. It also tests networks with no feedback, networks that learned nothing, and an ordinary lookup table. The predictions were written before any results, and the report says which of them held.

## Known weak points

1. During learning, we make the state match the view. That is the method, not a discovery.
2. Nearest-match lookup does part of the work, and we gave the neurons that ability.
3. Where its thoughts "are" is our reading of it.
4. The eye is moved from outside. ICONOS does not decide where to look.
5. There is one small, still scene. Another might be easier or harder.
6. This is not Magnus.

## Credits

Designed by Mario Gianota. Requirements, design and program written with Claude (Anthropic). Inspired by Igor Aleksander's Magnus.
